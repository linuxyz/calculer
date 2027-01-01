# Calculer

[English](README.md)

基于 GPL-3.0 [PARI](https://pari.math.u-bordeaux.fr/) 2.19.1 库的 Android 计算器。

Calculer 是一款高端 GP 计算器：精确算术、`%n` 历史卡片、二维矩阵显示、Gboard 风格数学键盘、由 56 条已验证示例（v1.1.0，8 个分类、9 个 `.gp` 脚本）驱动的离线 `?` 帮助、真实 `ploth` SVG 绘图、横屏浮动键盘、`.gp` 文档管理，以及支持 JSON 导入导出的界面主题编辑器。设置支持跟随系统 / English / 简体中文 / Français。本应用是独立的 GPL-3.0 项目，并非 PARI/GP 官方产品。

## 界面截屏

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/portrait-basic.png" alt="竖屏基本计算与二维矩阵" width="240" /><br /><sub>竖屏 · 基本计算与二维矩阵</sub></td>
    <td align="center"><img src="docs/screenshots/portrait-formulas.png" alt="竖屏原生 LaTeX 公式渲染" width="240" /><br /><sub>竖屏 · 原生 LaTeX 公式排版</sub></td>
    <td align="center"><img src="docs/screenshots/portrait-plot.png" alt="竖屏 ploth 函数绘图" width="240" /><br /><sub>竖屏 · 内联 <code>ploth</code> 矢量绘图</sub></td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/landscape-plot.png" alt="横屏绘图与浮动键盘" width="740" /><br />
  <sub>横屏 · <code>ploth</code> 图像与浮动数学键盘</sub>
</p>

## 功能

- 竖屏计算器界面：纯文字 `Calculer` 标题、`\p` 精度、`EXACT` / `≈`、停止、文档、帮助与设置。用键盘 `=` 或 Enter 求值。计算器 / GP 专业模式放在设置中。求值失败时输入栏保留原表达式和光标；`%n =` 提示始终与 PARI/GP 的下一个历史编号一致
- 边到边布局：顶栏位于状态栏下方，键盘紧贴导航栏上方
- `%n` 结果卡片历史纸带；用强调样式标出最新 `%n`；点按 `%n` 可插入该引用。短的单行输入仍放在紧凑标题行。多行或较长脚本使用紧凑的 `%n` / 元数据 / 展开行，并在下方显示可横向滚动、最多五行的全宽代码块。长按卡片可填入输入栏、复制结果、复制输入、删除卡片或清空历史；全屏查看器也提供删除。这些操作只改显示纸带，不改变 PARI/GP 的 `%n` 编号。专业模式显示 PARI 类型与耗时。结果显示使用捆绑的 STIX Two Math 字体
- 符合条件的符号结果（分数、多项式、有理函数、幂级数等）使用 PARI `GENtoTeXstr` 与捆绑的 STIX Two Math 字体排成公式。普通数字保持可选中文本，矩阵仍用对齐的二维视图，复制仍得到 PARI/GP 纯文本
- 二维矩阵按列对齐并绘制通高括号。全屏查看器在放大结果上方显示完整输入（复制仍得到 PARI/GP 结果；代码块提供复制输入与填入输入栏）。绘图卡片保持可交互绘图，并增加可折叠代码栏，单行 `ploth(...)` 也可复制或填入输入
- 高分辨率 PARI 绘图（`ploth`、`plotrecth`、`plotdraw` 等）导出为 SVG，并在 `%n` 卡片内按当前浅色/深色主题显示。计算器模式隐藏原始包围盒向量。一次求值产生多张图时，卡片和全屏查看器显示紧凑的 `< 1 / N >` 切换器，展开卡片会打开当前选中的图
- 全屏绘图查看器提供裁剪视口、受限的双指缩放与平移，以及在窄屏上仍完整可见的放大 / 缩小 / 适应 / PNG / SVG 底栏。切换图时重置缩放与平移，PNG/SVG 导出当前显示的图
- 自定义五行数学键盘，启动时打开基础页：数字和四则运算，`ƒx` 集中常用科学函数，数论、代数、矩阵和绘图页各有专用快捷键。除基础页外，`…` 让上方四行在按键和可滚动的离线函数目录之间切换；点按手册条目即可插入。长按退格可清空输入；`abc` 切换至系统输入法。每个按键都提供屏幕阅读器朗读标签。输入栏最多约五行后内部滚动，键盘按钮可收起或恢复竖屏分类栏与键盘（或横屏浮动键盘）
- 设置可将键盘标签切换为数学符号或 GP 函数名；按键仍插入 PARI/GP 语法
- 光标位于函数调用内时，输入栏显示单行参数提示并高亮当前参数；其余时间输入栏保持干净
- Gboard 风格长按气泡：按住、滑动、松手选择；左右边缘防裁切；函数键显示签名、帮助与 `?` 示例入口
- 横屏布局：可滚动显示区与输入栏保持不被遮挡，加上可拖动、半透明的浮动键盘；可折叠为胶囊按钮，并在检测到实体键盘时自动隐藏。输入栏键盘按钮可收起或恢复浮动面板。顶部紧凑拖动手柄用于移动键盘，五行按键会按横屏可用高度自动缩放，保证每一行都完整可见且可点按
- `.gp` 文档管理：手机全宽编辑器，提供新建 / 打开（系统文件浏览） / 保存 / 另存为 / 删除 / 示例、行号与编辑区共用纵向滚动的等宽编辑器、在会话中运行、填入输入栏。新建、打开或载入内置示例前，若有未保存编辑会先确认
- 光标位于已知 PARI 函数上时显示上下文 `? <fn>` 操作
- 离线 `?` 帮助提供内置 PARI/GP 手册的函数签名、说明和可运行示例。在计算器提交 `?函数名`，或在帮助页按函数名搜索
- 设置：外观（浅色 / 深色 / 跟随系统）、语言（跟随系统 / `zh-CN` / `en` / `fr`）、计算器 / GP 专业、键盘标签、`\p`、`parisizemax`、角度单位、触感、括号配对、蓝牙键盘自动隐藏、`init.gp`、会话保持、启动会话，以及打开可滚动 Material 3 对话框的开源许可按钮。开启会话保持后，下次启动会恢复已保存的 `%n` 卡片且不会重新运行脚本；点按恢复的卡片会插入保存的结果值
- 界面主题编辑器：先选择浅色或深色，应用内置预设（`Classic Light`、`Paper Serif Light`、`Solarized Light`、`GitHub Light`、`Catppuccin Latte`、`Gruvbox Light`、`Midnight Dark`、`High Contrast Dark`、`Dracula`、`Nord`、`Solarized Dark`、`Tokyo Night`、`Gruvbox Dark`、`Monokai`）或自定义主题，并通过实时预览调整全局颜色、显示/输入字体、键盘按键、横屏不透明度，以及帮助 / `.gp` 编辑器字体。字体可选系统黑体、等宽、衬线与数学字体
- 主题分享：复制 JSON、分享 `.calculer-theme.json` 文件、通过存储访问框架导入导出，或粘贴 JSON；缺失字段回退到目标模式的默认值
- 共用 `SessionViewModel` / `PariSession`，切换模式或配置变更后仍保留 `%n` 历史

## 架构

- `PariEngine` / `libcalculer_jni.so`：在单一后台工作线程上运行的线程安全 PARI/GP 2.19.1 运行时，支持中断求值，并内置无界面 SVG 绘图引擎（`pari_set_plot_engine` + `rect2svg`）
- `SessionViewModel`：输入、求值、`%n` 纸带、绘图、帮助 / 设置 / 文档浮层与主题目录
- `CalculerTheme` / `CompositionLocal` 令牌驱动竖屏、横屏键盘、放大浮层、帮助、文档与设置
- `ExampleRepository`：解析 `manifest.json` 及其列出的分类 JSON（`zh` / `en` / `fr`）
- Jetpack Compose 界面，按约 411 dp 手机宽度（Pixel 6，420 dpi）调整间距与按键高度

示例资源包提供可运行的帮助示例，以及模拟器精度测试使用的预期结果（`expected_gp`）。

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
头文件、库和 PARI 数据（`elldata` 等）安装到 `app/src/main/cpp/third_party/pari/<abi>/`。APK 在 `app/src/main/assets/pari/elldata/` 内置 `ellinit("11a1")` 所需的椭圆曲线数据。PARI 使用 `--graphic=svg` 配置；Android 引擎安装自己的绘图回调，使 `ploth` 直接返回 SVG，无需 X11 或外部查看器。

## 构建与测试

```bash
./scripts/run-native-tests.sh
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

Debug APK 输出到 `app/build/outputs/apk/debug/app-debug.apk`。Release 构建启用 R8/ProGuard。若要生成已签名的 Release APK，请设置 `ANDROID_KEYSTORE_FILE`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS` 与 `ANDROID_KEY_PASSWORD`（或对应的 Gradle 属性）后运行 `./gradlew assembleRelease`。签名 APK 输出到 `app/build/outputs/apk/release/app-release.apk`。密钥库不会进入 git。

最新一次成功的 `main` CI 构建：[ci-latest](https://github.com/linuxyz/calculer/releases/tag/ci-latest)。

GitHub Actions 包含构建任务（原生测试、JVM 单元测试、lint、Debug APK、androidTest APK 与 `assembleRelease`），以及两个并行的 x86_64 KVM 模拟器任务，均安装构建任务产出的同一组 Debug APK：Pixel 6（API 30，420 dpi）与 Pixel 11（1080×2424，420 dpi，可用的最新 Google APIs / AOSP 系统镜像）。两项任务都会运行界面交互仪器测试、用真实 JNI 引擎核对示例，并分别上传截图（`emulator-screenshots` 与 `emulator-screenshots-pixel11`）。若配置了 `ANDROID_KEYSTORE_BASE64`，CI 会签署 Release APK、用 `apksigner` 校验，并发布 `calculer-release.apk`（或 `calculer-<tag>-release.apk`）与 `SHA256SUMS.txt`。若未配置密钥库，CI 仍会构建未签名 Release APK 以验证 R8，并发布 debug 签名的回退包。

## 许可

本项目采用 GPL-3.0。PARI 库采用 GPL-2.0-or-later。STIX Two Math 采用 SIL Open Font License 1.1（`licenses/OFL.txt`）。AndroidX、Jetpack Compose 与 Kotlin 采用 Apache-2.0。设置 → 开源许可列出全部运行时库与捆绑资源。
