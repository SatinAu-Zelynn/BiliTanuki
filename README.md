<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" width="120" height="120" alt="BiliTerminal-WearOS">

# BiliTerminal-WearOS

### 哔哩终端 · Wear OS 重制版（Material 3 Expressive）

[![Platform](https://img.shields.io/badge/Platform-Wear%20OS-4285F4?logo=wearos&logoColor=white)](https://developer.android.com/wear)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20MD3E-3DDC84?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/androidx/releases/wear-compose-m3)
[![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)

</div>

<p align="center">
<a href="#简介">简介</a> &nbsp;&bull;&nbsp;
<a href="#核心特性">核心特性</a> &nbsp;&bull;&nbsp;
<a href="#安装方式">安装方式</a> &nbsp;&bull;&nbsp;
<a href="#项目架构与技术栈">技术栈</a> &nbsp;&bull;&nbsp;
<a href="#致谢与声明">致谢与声明</a>
</p>

## 简介

**BiliTerminal-WearOS** 是基于开源项目 [哔哩终端（BiliClient）](https://gitee.com/RobinNotBad/BiliClient) 衍生并面向现代 **Wear OS** 智能手表重制的轻量级第三方哔哩哔哩（B 站）客户端。

原版哔哩终端（名字来源于《原神》中的“虚空终端”）采用经典的 `Java` + `XML` 架构，以极致轻量和兼容老旧设备著称；而 **BiliTerminal-WearOS** 在延续“轻量、可用、流畅”核心理念的基础上，全面采用 **Kotlin + Jetpack Compose for Wear OS + Material 3 Expressive (MD3E)** 进行现代化重构，针对圆形表盘交互与现代 Wear OS 系统进行了深度适配。

> [!NOTE]
> 本项目为基于原版哔哩终端的 Wear OS 独立修改/重制分支，与原版开发组及其他第三方 B 站浏览软件无直接隶属关系。请遵守开源社区约定，**谢绝在无关评论区提及终端**。

## 核心特性

- **原生 Material 3 Expressive (MD3E) 界面**：基于 Jetpack Compose for Wear OS 与自定义 MD3E 组件体系打造，专为手表小屏与圆形表盘交互优化，兼顾流畅度与现代视觉体验。
- **完整的 B 站核心浏览体验**：
  - **首页与推荐流**：支持主菜单快速导航与推荐/信息流浏览。
  - **视频详情与评论区**：支持查看视频信息、分集与评论区互动。
  - **独立播放引擎**：内置专为手表端封装的播放引擎与控制界面，抬腕即可流畅观看视频。
  - **社交与直播**：支持动态/社交内容浏览以及直播观看。
  - **个人空间与离线缓存**：支持查看个人空间、管理本地离线缓存内容，并配合后台任务（Worker）稳定执行缓存等操作。
- **便捷登录与实用工具**：
  - 支持在手表端生成二维码进行 **扫码登录**。
  - 完整支持 B 站 **WBI 签名** 鉴权、**AV / BV 号互转** 与 **深链（Deep Link）解析**。
  - 内置偏好设置中心与本地崩溃捕获机制，便于日常使用与问题排查。

## 系统与环境要求

- **手表系统**：Wear OS（建议使用较新版本 Wear OS，具体最低系统版本请以 `app/build.gradle.kts` 中的 `minSdk` 为准）
- **网络环境**：手表独立连网即可直接访问 B 站服务，无需常驻手机配套 App

## 安装方式

### 方式一：下载 APK 并通过 ADB 安装（推荐）

前往 [Releases](https://github.com/SatinAu-Zelynn/BiliTerminal-WearOS/releases) 页面下载最新版本的安装包，通过 ADB 安装至手表：

1. 在手表 **设置 → 系统 → 关于 → 版本号** 连续点击 7 次开启开发者选项。
2. 进入 **开发者选项**，开启 **ADB 调试** 与 **无线调试**，在电脑终端配对并连接手表：
   ```bash
   adb pair <手表IP>:<配对端口>
   adb connect <手表IP>:<调试端口>