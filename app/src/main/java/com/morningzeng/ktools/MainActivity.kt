package com.morningzeng.ktools

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.morningzeng.ktools.enums.DrawerNavigationEnum
import com.morningzeng.ktools.model.seal.IconType
import com.morningzeng.ktools.ui.navigation.AppNavGraph
import com.morningzeng.ktools.ui.theme.KToolsTheme
import com.morningzeng.ktools.vm.MainViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KToolsTheme {
                // 管理抽屉的打开/关闭状态。使用 rememberDrawerState 来创建并在重组中记住该状态
                val drawerState = rememberDrawerState(DrawerValue.Closed)
                // 启动协程以打开和关闭抽屉
                val coroutineScope = rememberCoroutineScope()
                val viewModel = hiltViewModel<MainViewModel>()
                val topBarTitle by viewModel.topBarTitle

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    // 定义抽屉内容
                    drawerContent = {
                        ModalDrawerSheet {
                            // 抽屉头部区域
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.LightGray)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.head_image),
                                    contentDescription = "head image",
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                // 用户名
                                Text(
                                    text = "MorningZeng",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                // 邮箱
                                Text(
                                    text = "zengchennihon@gmail.com",
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            DrawerNavigation(viewModel.navController(), coroutineScope, drawerState)
                        }
                    },
                    // 定义屏幕主要内容
                    content = {
                        Scaffold(
                            topBar = {
                                TopAppBar(
                                    title = { Text(text = topBarTitle) },
                                    navigationIcon = {
                                        IconButton(onClick = {
                                            coroutineScope.launch { drawerState.open() }
                                        }) {
                                            Icon(Icons.Filled.Menu, "Menu")
                                        }
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        ) { innerPadding ->
                            AppNavGraph(
                                modifier = Modifier.padding(innerPadding),
                                mainViewModel = viewModel
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun DrawerNavigation(
    navController: NavHostController,
    coroutineScope: CoroutineScope,
    drawerState: DrawerState
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    DrawerNavigationEnum.entries.forEach { nav ->
        NavigationDrawerItem(
            label = { Text(text = nav.title) },
            icon = { IconTypeCompose(nav) },
            selected = currentDestination?.hierarchy?.any { it.route == nav.route } == true,
            onClick = {
                navController.navigate(nav.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
                coroutineScope.launch {
                    drawerState.close()
                }
            }
        )
    }
}

@Composable
fun IconTypeCompose(nav: DrawerNavigationEnum) {
    when (nav.icon) {
        is IconType.VI -> Icon(nav.icon.iv, nav.title)
        is IconType.PI -> Image(painterResource(nav.icon.id), nav.title)
    }
}