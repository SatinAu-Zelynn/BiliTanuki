<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" width="120" height="120" alt="BiliTanuki">

# BiliTanuki

### 面向 Wear OS 5+ 的第三方哔哩哔哩手表客户端（Material 3 Expressive）

<p><sub><font color="#888888">比狸比狸会一直热爱货币和战争！</font></sub></p>

[![Platform](https://img.shields.io/badge/Platform-Wear%20OS%205%2B-4285F4?logo=wearos&logoColor=white)](https://developer.android.com/wear)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20MD3E-3DDC84?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/androidx/releases/wear-compose-m3)
[![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)

</div>

<p align="center">
<a href="#简介">简介</a> &nbsp;&bull;&nbsp;
<a href="#核心特性">核心特性</a> &nbsp;&bull;&nbsp;
<a href="#安装方式">安装方式</a> &nbsp;&bull;&nbsp;
<a href="#项目架构与技术栈">技术栈</a> &nbsp;&bull;&nbsp;
<a href="#声明">声明</a>
</p>

## 简介

**BiliTanuki**（包名：`cn.satinau.bilitanuki`）是一款面向现代 **Wear OS** 智能手表打造的轻量级第三方哔哩哔哩（B 站）客户端。项目全面采用 **Kotlin + Jetpack Compose for Wear OS + Material 3 Expressive (MD3E)** 构建，针对圆形表盘交互与现代 Wear OS 系统进行了深度适配，支持独立连网使用。

## 核心特性

- **原生 Material 3 Expressive (MD3E) 界面**：基于 Jetpack Compose for Wear OS 与自定义 MD3E 组件体系打造，专为手表小屏与圆形表盘交互优化，兼顾流畅度与现代视觉体验。
- **完整的 B 站核心浏览体验**：
  - **首页与推荐流**：支持主菜单快速导航、推荐、热门、入站必刷、全站排行榜与番剧时间线浏览。
  - **视频详情与评论区**：支持查看视频信息、分集、合集与评论区互动。
  - **独立播放引擎**：基于 Media3 ExoPlayer 封装的手表端播放器，支持弹幕渲染、手势缩放、倍速与清晰度切换以及后台媒体会话控制。
  - **社交与直播**：支持动态浏览、消息私信以及直播观看。
  - **个人空间与离线缓存**：支持查看个人空间、历史记录、收藏夹，并通过 WorkManager 与 Room 管理本地离线缓存。
- **便捷登录与实用工具**：
  - 支持在手表端生成二维码进行 **扫码登录**。
  - 完整支持 B 站 **WBI 签名** 鉴权、**AV / BV 号互转** 与 **深链（Deep Link）解析**。
  - 内置偏好设置中心与本地崩溃捕获机制，便于日常使用与问题排查。

## 系统与环境要求

- **手表系统**：Wear OS 5.0（Android 14 / API 34）及以上
- **网络环境**：手表独立连网即可直接访问 B 站服务，无需常驻手机配套 App

## 安装方式

### 方式一：下载 APK 并通过 ADB 安装（推荐）

前往 [Releases](https://github.com/SatinAu-Zelynn/BiliTanuki/releases) 页面下载最新版本的安装包，通过 ADB 安装至手表：

1. 在手表 **设置 → 系统 → 关于 → 版本号** 连续点击 7 次开启开发者选项。
2. 进入 **开发者选项**，开启 **ADB 调试** 与 **无线调试**，在电脑命令行配对并连接手表：
   ```bash
   adb pair <手表IP>:<配对端口>
   adb connect <手表IP>:<调试端口>
   ```
3. 安装 APK：
   ```bash
   adb install -r app-release.apk
   ```

### 方式二：自行编译构建

1. 使用最新版 **Android Studio** 打开本仓库目录（需要 JDK 17+ 与对应 Android SDK）。
2. 连接已开启无线调试的 Wear OS 5+ 手表，直接点击 **Run** 即可编译安装；或通过 **Build → Generate Signed App Bundle / APK...** 导出正式签名版 `app-release.apk`。

## 项目架构与技术栈

| 模块 | 选型 |
| :--- | :--- |
| 语言与 UI | Kotlin + Jetpack Compose for Wear OS + Material 3 Expressive (`compose-material3`) |
| 依赖注入 | Hilt + KSP |
| 媒体播放 | AndroidX Media3 (ExoPlayer + DASH / HLS + MediaSession) |
| 网络与解析 | OkHttp + Retrofit + `kotlinx-serialization-json` + Jsoup |
| 本地存储与后台任务 | Room + Jetpack DataStore + WorkManager |
| 图片加载与二维码 | Coil 3 + ZXing Core |

## 声明

- 本项目为第三方哔哩哔哩 Wear OS 客户端，与哔哩哔哩官方无直接隶属关系。
- 本项目遵循 GPL-3.0 开源协议，仅供学习与个人使用。
