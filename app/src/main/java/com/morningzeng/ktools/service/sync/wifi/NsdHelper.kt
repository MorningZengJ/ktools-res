package com.morningzeng.ktools.service.sync.wifi

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * NSD（mDNS）设备发现辅助类
 *
 * 封装 Android NsdManager 的服务注册和发现功能。
 * 使用 _ktools-sync._tcp 服务类型在局域网内发现其他 KTools 设备。
 *
 * @author Morning Zeng
 * @since 2026-06-02
 */
@Singleton
class NsdHelper @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "NsdHelper"
        private const val SERVICE_TYPE = "_ktools-sync._tcp."
        private const val SERVICE_NAME = "KToolsSync"
    }

    private val nsdManager: NsdManager by lazy {
        context.getSystemService(Context.NSD_SERVICE) as NsdManager
    }

    private var registrationListener: NsdManager.RegistrationListener? = null
    private var isRegistered = false

    /**
     * 注册本机服务（供其他设备发现）
     *
     * @param port 服务端口号
     */
    fun registerService(port: Int) {
        if (isRegistered) return

        val serviceInfo = NsdServiceInfo().apply {
            serviceName = SERVICE_NAME
            serviceType = SERVICE_TYPE
            setPort(port)
        }

        registrationListener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {
                Log.d(TAG, "服务已注册: ${info.serviceName}")
                isRegistered = true
            }

            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                Log.e(TAG, "服务注册失败: $errorCode")
            }

            override fun onServiceUnregistered(info: NsdServiceInfo) {
                Log.d(TAG, "服务已注销")
                isRegistered = false
            }

            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                Log.e(TAG, "服务注销失败: $errorCode")
            }
        }

        nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, registrationListener!!)
    }

    /**
     * 注销本机服务
     */
    fun unregisterService() {
        registrationListener?.let {
            try {
                nsdManager.unregisterService(it)
            } catch (e: Exception) {
                Log.w(TAG, "注销服务异常", e)
            }
        }
        isRegistered = false
    }

    /**
     * 发现局域网内的 KTools 设备
     *
     * @return 发现的设备信息流（host, port, serviceName）
     */
    fun discoverServices(): Flow<NsdDiscoveredService> = callbackFlow {
        val discoveredServices = mutableSetOf<String>()
        val activeCallbacks = mutableSetOf<() -> Unit>()

        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {
                Log.d(TAG, "开始发现服务: $serviceType")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "发现服务: ${serviceInfo.serviceName}")
                // 过滤非本应用服务
                if (serviceInfo.serviceType.contains(SERVICE_TYPE.removeSuffix("."))) {
                    val cleanup = resolveService(serviceInfo) { resolved ->
                        val key = "${resolved.host}:${resolved.port}"
                        if (discoveredServices.add(key)) {
                            trySend(resolved)
                        }
                    }
                    if (cleanup != null) {
                        activeCallbacks.add(cleanup)
                    }
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "服务丢失: ${serviceInfo.serviceName}")
            }

            override fun onDiscoveryStopped(serviceType: String) {
                Log.d(TAG, "停止发现服务")
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.e(TAG, "启动发现失败: $errorCode")
                close(Exception("NSD 发现启动失败: $errorCode"))
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.e(TAG, "停止发现失败: $errorCode")
            }
        }

        nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)

        awaitClose {
            activeCallbacks.forEach { cleanup ->
                try {
                    cleanup()
                } catch (e: Exception) {
                    Log.w(TAG, "注销服务信息回调异常", e)
                }
            }
            activeCallbacks.clear()
            try {
                nsdManager.stopServiceDiscovery(discoveryListener)
            } catch (e: Exception) {
                Log.w(TAG, "停止发现异常", e)
            }
        }
    }

    /**
     * 解析服务地址
     *
     * API 34+ 使用 [registerServiceInfoCallback][NsdManager.registerServiceInfoCallback]，
     * API 26-33 回退至传统 ResolveListener API。
     * 保持一次性解析行为：首次 [onServiceUpdated][NsdManager.ServiceInfoCallback.onServiceUpdated]
     * 后立即注销回调。
     */
    private fun resolveService(
        serviceInfo: NsdServiceInfo,
        onResolved: (NsdDiscoveredService) -> Unit
    ): (() -> Unit)? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // API 34+: 使用 registerServiceInfoCallback
            val callback = object : NsdManager.ServiceInfoCallback {
                override fun onServiceUpdated(info: NsdServiceInfo) {
                    val host = info.hostAddresses.first().hostAddress ?: return
                    val port = info.port
                    val name = info.serviceName
                    Log.d(TAG, "服务解析成功: $name @ $host:$port")
                    onResolved(NsdDiscoveredService(host, port, name))
                    nsdManager.unregisterServiceInfoCallback(this)
                }

                override fun onServiceLost() {
                    Log.d(TAG, "服务在解析前丢失: ${serviceInfo.serviceName}")
                    nsdManager.unregisterServiceInfoCallback(this)
                }

                override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                    Log.e(TAG, "服务信息回调注册失败: $errorCode")
                }

                override fun onServiceInfoCallbackUnregistered() {
                    Log.d(TAG, "服务信息回调已注销: ${serviceInfo.serviceName}")
                }
            }
            nsdManager.registerServiceInfoCallback(serviceInfo, context.mainExecutor, callback)
            return { nsdManager.unregisterServiceInfoCallback(callback) }
        } else {
            // API 26-33: 传统 ResolveListener（已弃用但保持向下兼容）
            @Suppress("DEPRECATION")
            nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                    Log.e(TAG, "解析服务失败: $errorCode")
                }

                override fun onServiceResolved(info: NsdServiceInfo) {
                    val host = info.host?.hostAddress ?: return
                    val port = info.port
                    val name = info.serviceName
                    Log.d(TAG, "服务解析成功: $name @ $host:$port")
                    onResolved(NsdDiscoveredService(host, port, name))
                }
            })
            return null
        }
    }
}

/**
 * NSD 发现的设备信息
 */
data class NsdDiscoveredService(
    val host: String,
    val port: Int,
    val serviceName: String
)
