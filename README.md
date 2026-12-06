# ArkScreen - 公招助手

<p align="center">
  <img src="docs/images/app-icon.svg" alt="公招助手应用图标" width="128" height="128">
</p>

明日方舟与终末地的日常数据助手，支持公招识别、实时数据、干员资产、寻访统计与桌面组件。

[![最新版本](https://img.shields.io/github/v/release/blueskybone/ArkScreen?label=Release)](https://github.com/blueskybone/ArkScreen/releases/latest) [![下载量](https://img.shields.io/github/downloads/blueskybone/ArkScreen/total?label=Downloads)](https://github.com/blueskybone/ArkScreen/releases) ![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)

[下载最新版](https://github.com/blueskybone/ArkScreen/releases/latest) · [公招使用演示](https://www.bilibili.com/video/BV1624y1q7Cv) · [问题反馈](https://github.com/blueskybone/ArkScreen/issues)


## 应用截图

<table>
  <tr>
    <td width="25%"><img src="docs/images/home-arknights.png" alt="明日方舟首页" width="220"></td>
    <td width="25%"><img src="docs/images/home-endfield.png" alt="终末地首页" width="220"></td>
    <td width="25%"><img src="docs/images/realtime-arknights.png" alt="明日方舟实时数据" width="220"></td>
    <td width="25%"><img src="docs/images/realtime-endfield.png" alt="终末地实时数据" width="220"></td>
  </tr>
  <tr>
    <td><img src="docs/images/widget-appearance.png" alt="桌面组件外观设置" width="220"></td>
    <td><img src="docs/images/recruit-calculator.png" alt="公招计算" width="220"></td>
    <td><img src="docs/images/operators-endfield.png" alt="终末地干员资产" width="220"></td>
    <td><img src="docs/images/gacha-statistics.png" alt="明日方舟寻访统计" width="220"></td>
  </tr>
</table>

<p align="center">
  <img src="docs/images/recruit-overlay.jpg" alt="游戏内公招识别悬浮窗" width="600">
</p>


## 主要功能

### 游戏数据

- 首页可切换明日方舟与终末地，进入对应游戏的数据页面。
- 实时查看明日方舟理智、无人机、公招、会客室和训练室等状态，以及终末地实时数据。
- 查看干员数据。明日方舟支持练度、潜能、模组、未获取干员查询与分享图片生成。
- 明日方舟寻访支持官服与 B 服同步、统计报告、原始记录查看和本地导入导出；终末地支持角色与武器寻访统计。

### 快速公招

- 在游戏内截图识别公招标签，或手动选择标签计算结果。
- 支持自动模式，可调整悬浮窗与悬浮球外观。

### 桌面组件与签到

- 提供 1×1、1×2、2×2 和 2×3 桌面组件，支持多账号、多种布局与视觉主题。
- 可调整组件字体大小、透明度等外观设置。
- 支持明日方舟与终末地森空岛自动签到，也可以手动一键签到。

### 恢复提醒（实验功能）

* 支持明日方舟设置默认账号的恢复提醒，包括理智、专精等数据，目前需要配合桌面组件使用，且关闭省流模式。

## 快速开始

1. 从 [GitHub Releases](https://github.com/blueskybone/ArkScreen/releases) 下载并安装最新版本。
2. 在首页账号管理中添加森空岛账号，切换到明日方舟或终末地，查看对应游戏的实时数据与干员资产。
3. 如果需要明日方舟寻访统计，请单独添加寻访记录账号；终末地寻访统计使用森空岛账号下的终末地角色。
4. 进入“功能”页面，根据需要开启快速公招、自动签到和桌面组件，并授予对应权限。

## 账号说明

应用内的森空岛账号与明日方舟寻访记录账号相互独立。

| 账号 | 用途 |
| --- | --- |
| 森空岛账号 | 明日方舟与终末地实时数据、干员资产和签到，以及终末地寻访统计 |
| 寻访记录账号 | 同步与统计明日方舟寻访记录 |

账号凭证保存在应用本地。请不要向他人分享应用数据、备份文件或包含敏感信息的调试内容。

## 权限说明

| 权限或设置 | 用途 |
| --- | --- |
| 悬浮窗与截屏 | 在游戏内截图识别公招标签并展示结果 |
| 通知 | 展示签到、截图识别、组件刷新和应用下载等后台任务状态 |
| 后台运行、自启动与电池优化 | 提高自动签到和桌面组件定时刷新的可靠性 |
| 安装未知应用 | 仅在使用应用内更新并安装 APK 时需要 |

不同 Android 系统对后台任务限制不同。如果自动签到或组件刷新不稳定，请检查应用内对应功能的运行状态与权限提示。

## 运行环境

| 项目 | 要求 |
| --- | --- |
| Android 版本 | Android 8.0（API 26）及以上 |
| 网络 | 实时数据、签到和寻访同步等功能需要网络连接 |
| 快速公招 | 系统需支持截屏授权与悬浮窗 |

## 最新版本

### 2.4.0

- 新增首页游戏切换，支持明日方舟与终末地。
- 新增终末地实时数据、干员资产和寻访统计。
- 桌面组件支持多账号，增加字体大小、透明度等外观调整。
- 快速公招新增自动模式，支持调整悬浮窗与悬浮球外观。
- 调整首页及主要功能页面的 UI 与交互。

完整版本记录请查看 [CHANGELOG.md](CHANGELOG.md)。

## 声明

- 本项目源代码仅供学习与技术交流，使用时请遵守相关游戏与平台的使用规则。
- 本项目为个人开发的第三方工具，与鹰角网络、森空岛及相关游戏的官方运营方无隶属关系。相关游戏、角色、图片与商标等权利归各自权利人所有。
- 请通过本仓库提供的发布渠道获取应用。因其他人私自打包发行后造成的一切后果本方概不负责。
- 登录凭证属于敏感信息，请妥善保管，不要向他人提供，也不要公开包含凭证的截图、日志、应用数据或备份文件。
- 本项目按现状提供，不保证功能持续可用或数据完全准确。识别结果与统计数据仅供参考，请以游戏内实际信息为准，并自行备份需要保留的数据。

## 交流与反馈

- 使用问题与建议可提交至 [GitHub Issues](https://github.com/blueskybone/ArkScreen/issues)。
- QQ 交流群： `924153470`。