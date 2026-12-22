# 小西里影视 / xiaoxili-movies

一个自用的 Android 影视聚合播放器框架，基于 Kotlin + Jetpack Compose + Media3 ExoPlayer 开发。

> 本项目为开源播放器框架，**不内置任何影视内容、采集站接口、TVBox 源配置或 TMDB API Key**。所有数据源与配置均由用户自行提供，使用风险由用户自行承担。

## 功能

- TMDB 电影 / 电视剧榜单、筛选、搜索
- 详情页、演职员、主创、相似电影 / 相似剧集
- 收藏、观看历史、搜索记录
- 纯苹果 CMS v10 采集站聚合搜索
- 多季电视剧按季匹配、整剧兜底、按季 / 全部切换
- 支持 TVBox 单仓 / 多仓 JSON 导入，自动提取 `type=1` 的苹果 CMS 接口
- Media3 ExoPlayer 播放：横竖屏、全屏、进度拖动、播放信息面板
- 播放器保活、相似内容跳转、详情页返回栈
- 设置页：TMDB API Key、采集站域名、TVBox 导入、免责声明

## 技术栈

- Kotlin
- Jetpack Compose + Material 3
- Media3 ExoPlayer
- OkHttp
- kotlinx.serialization
- Coil
- TMDB API
- 苹果 CMS v10 JSON 接口

## 配置说明

首次安装后，App 内不包含任何 Key 和源，需要自行配置：

### 1. TMDB API Key

1. 打开 https://www.themoviedb.org/settings/api
2. 申请 v3 API Key 或 v4 Read Access Token
3. 进入 App「设置」→ 粘贴到 TMDB API Key → 保存并返回

### 2. 苹果 CMS 采集站

在「设置」→「采集站基础域名」中，每行填一个基础域名：

```text
https://cms-a.example.com
https://cms-b.example.com
