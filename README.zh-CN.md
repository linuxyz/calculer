# Calculer

[English](README.md)

基于 [PARI/GP](https://pari.math.u-bordeaux.fr/) 2.19.1 的 Android 计算器。

Calculer 是一款竖屏高端 GP 计算器：精确算术、`%n` 历史卡片、二维矩阵显示、Gboard 风格数学键盘、由 51 条已验证示例驱动的离线 `?` 帮助，以及支持 English / 简体中文 / Français 的设置页。

## 功能（第一阶段）

- 竖屏计算器界面：标准 / GP 专业模式、`\p` 精度、`EXACT` / `≈`、停止、`?` 与设置
- `%n` 结果卡片历史纸带；高亮最新 `%n`；专业模式显示 PARI 类型与耗时
- 二维矩阵渲染，以及非全屏放大浮层（约 86% × 80%），支持插入 `%n` 与复制
- 自定义数学键盘（无 Shift）：五列主键盘、可滑动函数页、`abc` 字母键盘
- Gboard 风格长按气泡：按住、滑动、松手选择；左右边缘防裁切；函数键显示签名、帮助与 `?` 示例入口
- 光标位于已知 PARI 函数上时显示上下文 `? <fn>` 胶囊
- 离线帮助浏览器读取 `app/src/main/assets/examples/`，支持一键填入并运行
- 设置：主题（系统/浅色/深色）、语言（`zh-CN` / `en` / `fr`）、`\p`、`parisizemax`、角度单位、触感、括号配对、蓝牙键盘自动隐藏、`init.gp`、会话保持、启动文件
- 共用 `SessionViewModel` / `PariSession`，切换模式或配置变更后仍保留 `%n` 历史

第二阶段将实现横屏浮动键盘、真实 `ploth` 绘图和 `.gp` 文档管理。当前架构已预留这些入口。

## 架构

- `PariEngine` / `libcalculer_jni.so`：线程安全的 PARI/GP 2.19.1 运行时
- `SessionViewModel`：输入、求值、`%n` 纸带、帮助与设置浮层
- `ExampleRepository`：解析 `manifest.json` 与七个分类 JSON（`zh` / `en` / `fr`）
- Jetpack Compose 界面，对齐 Calculer 竖屏原型的配色与键盘布局

示例资源包是帮助文本与模拟器精度测试（`expected_gp`）的唯一数据源。

## 环境要求

- JDK 17 或更新版本（CI 使用 JDK 21）
- Android SDK：platform 37、NDK `30.0.16248370`、CMake `4.4.5`
- PARI 宿主/原生测试需要 `perl`、`make` 与 C 编译器

## 构建 PARI/GP

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./scripts/build-pari.sh
```

脚本下载 `pari-2.19.1.tar.gz`，校验 SHA-256
`419553b11ff8c3ecb8e9031b7d91d7cee003a5d721e685fcb499565c96fe2943`，
若官方 Bordeaux 服务器不可用则回退到 Debian 源码镜像。
头文件、库和 PARI 数据（`elldata` 等）安装到 `app/src/main/cpp/third_party/pari/<abi>/`。APK 在 `app/src/main/assets/pari/elldata/` 内置 `ellinit("11a1")` 所需的椭圆曲线数据。

## 构建与测试

```bash
./scripts/run-native-tests.sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

Debug APK 输出到 `app/build/outputs/apk/debug/app-debug.apk`。

GitHub Actions 包含两个任务：构建任务（原生测试、JVM 单元测试、lint、APK），以及 x86_64 KVM 模拟器任务（界面仪器测试，并用真实 JNI 引擎核对非绘图示例）。

## 许可

本项目采用 GPL-3.0。PARI/GP 采用 GPL-2.0-or-later。
