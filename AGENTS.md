# Hash Android 项目开发规范

本规范适用于整个仓库。新功能和本次修改遵循以下约定，旧代码只在需求涉及的范围内调整。回复、文档和说明默认使用简体中文，代码标识符、命令和原始错误保留原文。

## 动手前先确定归属

1. 从用户操作找到现有入口，在同一业务模块找一个最接近的调用点。读页面、调用方和被调用方，确认已有行为及生命周期。
2. 对照下表查共享能力，再查[版本目录](gradle/libs.versions.toml)和所属模块的构建脚本。仅在现有入口不能满足需求时新增代码。
3. 页面专属的布局、状态、映射和交互留在业务模块。提出新的公共接口、基类或工具类时，说明它承载了哪些实际共享行为，或隔离了哪项具体依赖。一次方法转发、目录对称、假设以后复用，都不足以单独成立一个抽象。

## 模块地图

模块注册见[工程配置](settings.gradle.kts)，最终装配见[应用构建脚本](app/build.gradle.kts)。当前各 feature 分别依赖所需的 core，跨 feature 打开页面走路由。[:core:common 的构建脚本](core/common/build.gradle.kts)通过 `api` 暴露 widget、database、net、umengSdk；能访问某个类不等于业务实现应放进 common。

| 模块 | 哪些改动放这里 | 源码入口与接入方式 |
|---|---|---|
| `:app` | 应用入口、启动顺序、整包组装 | [App](app/src/main/java/com/hash/app/App.kt)、[SplashActivity](app/src/main/java/com/hash/app/SplashActivity.kt)；新增可达业务模块时核对应用依赖和合并后的清单。 |
| `:feature:main` | 主界面、底部导航、标签页组装 | [MainActivity](feature/main/src/main/java/com/hash/main/MainActivity.kt)、[MainPageAdapter](feature/main/src/main/java/com/hash/main/adapter/MainPageAdapter.kt)；通过路由取各业务 Fragment，发布按钮打开独立页面。 |
| `:feature:home` | 首页内容、精选新闻、开眼推荐和详情 | [HomeFragment](feature/home/src/main/java/com/hash/home/HomeFragment.kt)；主界面通过 `RouterFragmentPath.Home.HOME` 加载，业务适配与页面状态留在本模块。 |
| `:feature:discover` | 发现页 | [DiscoverFragment](feature/discover/src/main/java/com/hash/discover/DiscoverFragment.kt)；主界面通过 `RouterFragmentPath.Discover.DISCOVER` 加载。 |
| `:feature:release` | 发布入口与页面 | [ReleaseActivity](feature/release/src/main/java/com/hash/release/ReleaseActivity.kt)；调用方使用 `RouterActivityPath.Release.RELEASE`。 |
| `:feature:msg` | 消息页 | [MsgFragment](feature/msg/src/main/java/com/hash/msg/MsgFragment.kt)；通过 `RouterFragmentPath.Msg.MSG` 加载；消息页与声网 SDK 的接入状态分别核对。 |
| `:feature:mine` | 个人页、设置、崩溃日志展示、户型原生宿主 | [MineFragment](feature/mine/src/main/java/com/hash/mine/MineFragment.kt)、[FloorplanFlutterActivity](feature/mine/src/main/java/com/hash/mine/floorplan/FloorplanFlutterActivity.kt)；主界面走 Mine Fragment 路由，户型编辑器走 `Floorplan.EDITOR`。 |
| `:feature:login` | 登录表单、登录请求与结果处理 | [LoginActivity](feature/login/src/main/java/com/hash/login/LoginActivity.kt)、[LoginRepository](feature/login/src/main/java/com/hash/login/data/repository/LoginRepository.kt)；页面走 `RouterActivityPath.Login.LOGIN`，其他模块读取共享会话。 |
| `:core:common` | 页面基类、会话、加载态、图片、系统栏及公共扩展 | [BaseBindingFragment](core/common/src/main/java/com/hash/common/base/fragment/BaseBindingFragment.kt)、[LoginSession](core/common/src/main/java/com/hash/common/shared/session/LoginSession.kt)；业务按需调用已有基类、扩展或共享入口。 |
| `:core:widget` | 独立基础控件，目前主要是富文本控件 | [SmartTextView](core/widget/src/main/java/com/hash/widget/view/SmartTextView.kt)；布局或页面直接使用，通用图片加载、弹窗先查 common。 |
| `:core:router` | 跨模块页面路径、路由初始化、户型身份契约 | [RouterActivityPath](core/router/src/main/java/com/hash/router/RouterActivityPath.kt)、[RouterFragmentPath](core/router/src/main/java/com/hash/router/RouterFragmentPath.kt)、[FloorplanIdentityProvider](core/router/src/main/java/com/hash/router/FloorplanIdentityProvider.kt)；目标页标注 `@Route`，调用方用同一常量构建 ARouter 请求。 |
| `:core:net` | HTTP 客户端、响应转换、错误处理、请求与下载 | [LvHttp](core/net/src/main/java/com/hash/net/LvHttp.kt)、[RequestLaunch](core/net/src/main/java/com/hash/net/launch/RequestLaunch.kt)；feature 定义自己的接口与模型，经共享客户端创建服务。 |
| `:core:database` | Room 数据库、DAO、实体、迁移与崩溃记录 | [AppDataBase](core/database/src/main/java/com/hash/database/AppDataBase.kt)、[CrashLogStore](core/database/src/main/java/com/hash/database/store/CrashLogStore.kt)；记录崩溃复用 Store，结构变化核对迁移和[导出结构](schemas/core-database)。 |
| `:core:umengSdk` | 友盟 SDK 接入 | [UmengClient](core/umengSdk/src/main/java/com/hash/umengsdk/UmengClient.kt)；初始化已有 [InitManager](core/common/src/main/java/com/hash/common/manager/InitManager.kt) 调用点，涉及初始化时先核对时序。 |
| `:core:agora` | 声网 RTM 封装 | [RtmManager](core/agora/src/main/java/com/hash/agora/rtm/RtmManager.kt)；当前已注册，但应用和业务模块尚未直接依赖它；接入前核对实现和登录条件。 |
| `:core:video` | Media3 播放、队列、缓存、播放器视图、后台服务 | [VideoMedia](core/video/src/main/java/com/hash/video/api/VideoMedia.kt)、[EmbeddedVideoPlayerView](core/video/src/main/java/com/hash/video/ui/player/EmbeddedVideoPlayerView.kt)、[VideoPlaybackQueueManager](core/video/src/main/java/com/hash/video/api/VideoPlaybackQueueManager.kt)；页面使用媒体模型、播放器视图和播放控制入口。 |

## 按任务查找已有能力

| 任务 | 优先使用 | 已有调用与适用范围 |
|---|---|---|
| XML 页面与绑定 | [BaseBindingActivity](core/common/src/main/java/com/hash/common/base/activity/BaseBindingActivity.kt)、[BaseBindingFragment](core/common/src/main/java/com/hash/common/base/fragment/BaseBindingFragment.kt) | [FeaturedTabFragment](feature/home/src/main/java/com/hash/home/ui/featured/FeaturedTabFragment.kt) 在 `layoutId` 指定布局，通过 `binding` 访问视图，交互、加载和观察分别放进对应钩子。 |
| 加载与弹窗 | 页面基类的 `showLoading`、[LoadingDialog](core/common/src/main/java/com/hash/common/base/dialog/LoadingDialog.kt)；ViewModel 发起加载可查 [BaseViewModel](core/common/src/main/java/com/hash/common/base/viewmodel/BaseViewModel.kt) | [LoginActivity](feature/login/src/main/java/com/hash/login/LoginActivity.kt) 按登录状态控制弹窗；[NewsDetailViewModel](feature/home/src/main/java/com/hash/home/ui/featured/detail/vm/NewsDetailViewModel.kt) 在请求期间发布加载状态。刷新控件已有反馈时沿用该反馈。 |
| 图片与封面 | [ImageLoaderCore](core/common/src/main/java/com/hash/common/utils/image/ImageLoaderCore.kt)、[ImageLoaderExtensions](core/common/src/main/java/com/hash/common/utils/image/ImageLoaderExtensions.kt)；XML 绑定见 [BindingImageAdapter](core/common/src/main/java/com/hash/common/bindingAdapter/BindingImageAdapter.kt) | [FeaturedTabAdapter](feature/home/src/main/java/com/hash/home/ui/featured/adapter/FeaturedTabAdapter.kt) 为新闻图配置裁剪和圆角；[NewsDetailActivity](feature/home/src/main/java/com/hash/home/ui/featured/detail/NewsDetailActivity.kt) 通过 `ImageLoader.loadImageSize` 取封面尺寸。 |
| 列表刷新与分页 | SmartRefreshLayout、现有适配器和页面 ViewModel | [FeaturedTabFragment](feature/home/src/main/java/com/hash/home/ui/featured/FeaturedTabFragment.kt) 对接刷新与加载更多；[FeaturedTabViewModel](feature/home/src/main/java/com/hash/home/ui/featured/vm/FeaturedTabViewModel.kt) 管理页码、互斥请求和末页，适配器接收新列表快照。 |
| 普通业务请求 | [HomeApiServices](feature/home/src/main/java/com/hash/home/data/api/HomeApiServices.kt) 示范 `LvHttp.createApi`，[RequestLaunch](core/net/src/main/java/com/hash/net/launch/RequestLaunch.kt) 提供请求入口 | [FeaturedTabRepository](feature/home/src/main/java/com/hash/home/data/repository/FeaturedTabRepository.kt) 通过 `request { … }.execute()` 发起请求，处理错误并向上交付数据。业务接口和缓存策略属于 feature。 |
| 当前用户与登录态 | [LoginSession](core/common/src/main/java/com/hash/common/shared/session/LoginSession.kt)、[UserSessionStore](core/common/src/main/java/com/hash/common/shared/storage/UserSessionStore.kt) | [LoginRepository](feature/login/src/main/java/com/hash/login/data/repository/LoginRepository.kt) 保存用户并刷新状态；[UserInfoRepository](feature/mine/src/main/java/com/hash/mine/data/repository/UserInfoRepository.kt) 读取共享会话并处理退出。 |
| 键值缓存 | [MMkvExt](core/common/src/main/java/com/hash/common/ext/MMkvExt.kt) 中的对象读写扩展 | [FeaturedTabRepository](feature/home/src/main/java/com/hash/home/data/repository/FeaturedTabRepository.kt) 通过 `mmkvGetTypeObject` 和 `mmkvPutObject` 读写首页缓存。其他业务按自己的数据语义决定缓存范围和有效期。 |
| 结构化持久化 | [AppDataBase](core/database/src/main/java/com/hash/database/AppDataBase.kt)、[CrashLogStore](core/database/src/main/java/com/hash/database/store/CrashLogStore.kt) | [NetInitializer](core/common/src/main/java/com/hash/common/startup/NetInitializer.kt) 使用 `CrashLogStore.recordException` 记录网络异常；Room 结构改动同时考虑已有安装的升级路径。 |
| 系统栏与输入法 | [SystemBarInsets](core/common/src/main/java/com/hash/common/ui/insets/SystemBarInsets.kt) 中的 View 扩展 | [SettingsActivity](feature/mine/src/main/java/com/hash/mine/setting/SettingsActivity.kt) 对工具栏和滚动内容分别应用 Insets；[MainActivity](feature/main/src/main/java/com/hash/main/MainActivity.kt) 处理底栏。先确认父容器已消费哪些边距。 |
| 视频与播放队列 | [VideoMedia](core/video/src/main/java/com/hash/video/api/VideoMedia.kt)、[EmbeddedVideoPlayerView](core/video/src/main/java/com/hash/video/ui/player/EmbeddedVideoPlayerView.kt)、[VideoPlaybackQueueManager](core/video/src/main/java/com/hash/video/api/VideoPlaybackQueueManager.kt) | [NewsDetailActivity](feature/home/src/main/java/com/hash/home/ui/featured/detail/NewsDetailActivity.kt) 将业务条目转为媒体模型并协调页面宿主；[NewsVideoEpisodeDetailActivity](feature/home/src/main/java/com/hash/home/ui/featured/detail/NewsVideoEpisodeDetailActivity.kt) 演示设置队列、按 token 切集和释放。 |

**数据驱动页面的分工。** 以精选列表为例，Fragment 接收点击、刷新手势并渲染结果；ViewModel 决定刷新还是追加，维护请求状态；Repository 调接口、合并相同的在途请求并管理缓存。简单展示页只保留需求实际用到的部分。照搬精选页的多级缓存或额外创建 UseCase、Repository 接口，均须有本功能的具体理由。

**引入依赖。** 图片优先用 common 的 Glide 入口，普通请求用 net 的 Retrofit / OkHttp 封装，播放器由 video 管理 Media3。项目同时采用版本目录和模块内直接声明，见 [网络依赖](core/net/build.gradle.kts)及[数据库依赖](core/database/build.gradle.kts)。新增三方库时说明现有能力的缺口，把依赖声明在使用它的模块；只有需要将类型暴露给消费者时才使用 `api`。

## 特殊接入边界

- **启动与恢复。** [SplashActivity](app/src/main/java/com/hash/app/SplashActivity.kt) 在首帧之后依次初始化 MMKV、网络和 ARouter。从最近任务、通知或深链恢复时，系统可能直接重建业务页面。修改这些入口须验证进程重建路径；现状和待处理问题见 [LvHttp 初始化记录](docs/lvhttp-initialization-follow-up.md)。
- **Flutter 户型。** [mine 的构建脚本](feature/mine/build.gradle.kts)使用[本地 Maven 仓库](feature/mine/libs/floorplan/repo)的 Flutter Release AAR，各变体共用该产物。原生路由、引擎与 MethodChannel 在 [FloorplanFlutterActivity](feature/mine/src/main/java/com/hash/mine/floorplan/FloorplanFlutterActivity.kt)，票据交换在 [FloorplanTicketRepository](feature/mine/src/main/java/com/hash/mine/data/repository/FloorplanTicketRepository.kt)，签发逻辑在[票据云函数](cloudfunctions/issue-floorplan-ticket/index.js)。Flutter 通过 `com.hash.floorplan/auth` 的 `issueCloudBaseTicket` 获取短期票据；Hash 登录 Cookie 只由原生侧提交给受信任的签发端。修改协议时同步核对成功、未登录、签发失败三个结果。

## 三类常见改动怎样验收

在仓库根目录使用 JDK 21 和 Gradle Wrapper。按实际影响选择命令；本地单测验证逻辑，跨模块装配、生命周期和设备交互另行验证。

| 需求 | 实现落点与参考 | 验证 |
|---|---|---|
| 给首页加分页列表 | 放在 `:feature:home` 对应业务目录，顺着精选 Fragment → ViewModel → Repository 查入口；其他业务的列表归所属 feature。 | 本地运行 `./gradlew :feature:home:testDebugUnitTest`；页面验证首屏、刷新后重新分页、末页、失败重试与连续触发。 |
| 从另一个模块打开业务页面 | 在 router 定义路径；目标 feature 注册页面，调用方按 [MainActivity](feature/main/src/main/java/com/hash/main/MainActivity.kt) 打开 [ReleaseActivity](feature/release/src/main/java/com/hash/release/ReleaseActivity.kt) 的方式传参，核对目标模块已装配。 | 运行 `./gradlew :app:assembleDebug` 检查整包装配；在设备上从真实入口点击，验证到达、参数与返回。现有应用级设备测试用 `./gradlew :app:connectedDebugAndroidTest`。 |
| 给详情页接入视频 | 详情所属 feature 映射媒体与页面状态；按 [NewsDetailActivity](feature/home/src/main/java/com/hash/home/ui/featured/detail/NewsDetailActivity.kt) 接入播放器，沿用现有 token 的控制与释放路径。 | 本地运行 `./gradlew :core:video:testDebugUnitTest`；连接设备或模拟器运行 `./gradlew :core:video:connectedDebugAndroidTest`，再从实际页面检查播放、切换展示、返回和离页释放。 |

户型票据相关改动可运行 `./gradlew :feature:mine:testDebugUnitTest`，云端改动在[云函数目录](cloudfunctions/issue-floorplan-ticket)运行 `npm test`。

模块职责、公开入口或依赖方向发生变化时，在同一次改动中更新本文件。历史设计和实施计划用于了解背景；判断当前行为时，以已注册模块、构建脚本、源码及实际调用为准。
