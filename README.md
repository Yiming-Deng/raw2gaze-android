# raw2gaze-android 项目说明

这是 `raw2gaze` 的 Android 端应用。当前版本使用前置摄像头采集人脸图像，通过完整 EFE ONNX 模型实时推理注视方向和屏幕注视点，并在应用内或全局悬浮层中显示注视点。

本文档面向新的项目负责人：按顺序读完后，应该可以完成环境准备、构建安装、真机运行、核心功能定位、模型替换和问题排查。

## 当前版本结论

- 应用包名：`com.raw2gaze.android`
- 当前版本号：`0.1.0`
- 最低 Android 版本：Android 8.1，对应 `minSdk 27`
- 目标 Android 版本：Android 15，对应 `targetSdk 35`
- 开发语言和界面技术：Kotlin、Jetpack Compose
- 相机框架：CameraX
- 模型推理框架：ONNX Runtime Android
- 人脸检测：Google ML Kit Face Detection
- 当前默认模型：`app/src/main/assets/mobile_bundle/efe_mobile_v2_fp32.onnx`
- 当前模型输入尺寸：`1 x 3 x 240 x 320`
- 当前版本默认使用 FP32 模型。旧的 INT8 候选模型已经移除，因为注视点精度验证未通过。

## 功能范围

当前应用包含以下主要功能：

- 屏幕信息配置：填写或读取屏幕宽度、高度、物理尺寸等信息。
- 相机内参配置：读取或填写前置摄像头内参。
- 相机外参配置：填写摄像头相对屏幕的位置和姿态。
- 五点校准：采集五个校准点，用线性补偿模型修正最终屏幕注视点。
- 实时眼动跟踪：前台服务持续采集相机图像并执行模型推理。
- 全局注视点悬浮层：在应用外也可以显示注视点。
- 注视输入：通过注视点选择键盘或需求按钮。
- 看护助手：提供医疗护理、生活起居、调整设备、身体感受等看护需求入口。
- 开发者中心：查看模型输入图像、模型裸输出、帧率信息，并控制滤波开关。

## 快速上手

### 1. 准备 Android 开发环境

需要安装：

- JDK 17
- Android Studio 或 Android SDK 命令行工具
- Android SDK Platform 35
- Android SDK Build Tools 35.0.0
- Android Platform Tools，用于使用 `adb`

Windows 环境下，项目根目录需要有本机 SDK 路径文件 `local.properties`：

```properties
sdk.dir=C\:\\Users\\Administrator\\AppData\\Local\\Android\\Sdk
```

`local.properties` 是本机配置文件，不应该提交到 Git。

### 2. 构建和测试

在项目根目录执行：

```powershell
.\gradlew.bat clean :app:testDebugUnitTest :app:assembleDebug
```

构建成功后，调试安装包位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

### 3. 安装到真机

先确认设备已经连接：

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices
```

安装应用：

```powershell
& $adb install -r app\build\outputs\apk\debug\app-debug.apk
```

启动应用：

```powershell
& $adb shell monkey -p com.raw2gaze.android 1
```

如果连接了多台设备，需要在命令里加设备编号：

```powershell
& $adb -s <device-id> install -r app\build\outputs\apk\debug\app-debug.apk
& $adb -s <device-id> shell monkey -p com.raw2gaze.android 1
```

### 4. 第一次运行需要授予权限

应用需要以下权限：

- 相机权限：用于前置摄像头采集。
- 通知权限：用于前台服务通知。
- 悬浮窗权限：用于显示全局注视点。

如果悬浮窗没有显示，优先检查系统设置里的“显示在其他应用上层”权限。

## 推荐验收流程

新设备或新负责人接手后，建议按下面顺序验收：

1. 打开应用，进入屏幕信息界面，读取或填写屏幕信息。
2. 进入相机内参界面，读取前置摄像头内参。
3. 进入相机外参界面，填写摄像头相对屏幕的位置。
4. 返回主界面，启动眼动跟踪。
5. 确认开发者中心能看到模型输入图像、模型裸输出和帧率。
6. 确认全局注视点能跟随眼动移动。
7. 进入校准界面完成五点校准，再观察校准前后注视点是否改善。
8. 测试横屏和竖屏下主界面、注视输入、看护助手、开发者中心是否显示正常。

应用允许不校准直接运行。校准的作用是对模型输出的屏幕点做线性补偿，不是模型训练，也不会修改 ONNX 模型。

## 项目目录

```text
app/src/main/java/com/raw2gaze/android/
  MainActivity.kt        主界面、子界面、导航和大部分 Compose 界面
  assets/                模型资产加载
  calibration/           校准采集、线性补偿模型、校准结果存储
  camera/                CameraX 控制、相机预览、人脸裁剪、内参读取
  debug/                 开发者中心使用的实时调试状态
  geometry/              屏幕和相机几何计算
  live/                  实时眼动前台服务
  model/                 ONNX 推理、模型输入预处理、模型输出后处理
  overlay/               全局注视点悬浮层、注视点绘制、显示滤波
  performance/           性能和实时管线基准测试辅助代码
  profile/               设备屏幕、内参、外参配置存储
  smoke/                 模型冒烟测试和回放测试

app/src/main/assets/mobile_bundle/
  efe_mobile_v2_fp32.onnx              当前运行模型
  mobile_bundle_manifest.json          模型包描述
  android_v2_smoke_vectors/            模型冒烟测试向量

app/src/test/java/com/raw2gaze/android/
  calibration/           校准模型测试
  geometry/              几何计算测试
  model/                 模型后处理测试
  overlay/               注视点滤波测试
  profile/               设备配置测试

scripts/
  常用构建、安装、启动、验收和性能测试脚本
```

## 核心运行链路

实时眼动跟踪的主链路如下：

```text
LiveGazeForegroundService
  -> LiveGazeCameraController
  -> CameraX 前置摄像头采集
  -> ML Kit 人脸检测
  -> FaceCropper / FaceImagePreprocessor
  -> FullEfeOnnxRunner
  -> EfePostprocessor / GazePointEstimator
  -> GazeCalibrator
  -> GazeDisplayFilter
  -> GazeOverlayState
  -> GazeOverlayView / 应用内界面
```

关键点：

- 输入模型的图像来自前置摄像头实时帧。
- 模型推理输出包含三维视线原点、三维视线方向、屏幕注视点和有效性标记。
- 屏幕注视点会被约束在当前屏幕范围内。
- 滤波只影响显示出来的注视点，不应该改变模型裸输出。
- 校准只影响最终屏幕点补偿，不会影响模型输入和模型推理。

## 当前模型包

模型包路径：

```text
app/src/main/assets/mobile_bundle/
```

当前模型文件：

```text
efe_mobile_v2_fp32.onnx
```

模型运行输入：

```text
face_img
resized_camera_matrix
screen_transformation
inv_screen_transformation
```

模型运行输出：

```text
pred_origin_3d
pred_gaze_vector
pred_pog_screen
ray_valid
```

`mobile_bundle_manifest.json` 记录当前模型名称、输入尺寸、输出名称、冒烟测试路径和历史验证指标。替换模型时，需要同步更新这个文件。

## 替换模型流程

替换模型时建议按下面步骤做：

1. 把新的 ONNX 模型放到 `app/src/main/assets/mobile_bundle/`。
2. 修改 `mobile_bundle_manifest.json` 里的 `default_model`、候选模型名称、输入尺寸和说明。
3. 检查 `FullEfeOnnxRunner.kt` 中的输入和输出名称是否与新模型一致。
4. 如果输入尺寸变化，检查 `FaceImagePreprocessor.kt`、`FullEfeInputs.kt` 和相关测试。
5. 如果输出语义变化，检查 `EfePostprocessor.kt` 和 `GazePointEstimator.kt`。
6. 运行单元测试和调试包构建。
7. 在真机开发者中心观察模型输入图像、模型裸输出、推理帧率和注视点表现。
8. 确认注视点可以移动、不会异常固定、不会大范围跳变后，再把新模型设为默认模型。

当前原则：量化模型只有在真机注视点效果通过验证后，才能替换 FP32 默认模型。

## 设备配置说明

设备配置由 `profile/` 模块管理，主要包含：

- 屏幕信息：屏幕像素宽高、物理尺寸等。
- 相机内参：焦距、主点等 Camera2 能读取到的参数。
- 相机外参：摄像头相对屏幕的位置和姿态。

屏幕坐标单位以界面和代码中的当前配置为准。开发者中心里的“模型裸输出”用于排查模型输出本身，不等同于最终绘制到屏幕上的坐标。最终显示坐标还会经过后处理、校准、范围约束和滤波。

外参目前主要依赖人工填写。Android 系统一般不能可靠读取摄像头相对屏幕的完整外参，因此新设备接入时必须认真确认外参配置。

## 校准说明

校准流程是五点校准：

1. 用户依次注视并点击五个校准点。
2. 系统记录模型输出点和目标点。
3. 校准模块拟合线性补偿关系。
4. 实时运行时用补偿关系修正最终屏幕注视点。

校准结果可以清空。清空后应用回到未校准状态，但仍然允许直接运行眼动跟踪。

校准过程中不应该显示普通注视点，只应该显示校准点。如果校准界面出现普通注视点，需要检查全局悬浮层状态和校准界面对注视点显示的屏蔽逻辑。

## 开发者中心

开发者中心用于判断问题出在采集、模型、后处理、校准还是显示层。

重点观察：

- 模型输入图像：确认输入模型的人脸图像方向、裁剪和尺寸是否正确。
- 模型裸输出：确认 `pred_origin_3d`、`pred_gaze_vector`、`pred_pog_screen`、`ray_valid` 是否稳定且数值合理。
- 帧率：区分相机采集帧率、模型推理帧率和注视点显示刷新率。
- 滤波开关：关闭滤波后看模型输出和后处理是否本身抖动，开启滤波后看显示是否稳定。

如果模型输入图像正常但裸输出异常，优先检查模型文件、输入归一化、输入尺寸和输入张量名称。

如果裸输出正常但显示异常，优先检查后处理、屏幕配置、校准补偿、范围约束和滤波。

## 常用脚本

Windows PowerShell 可直接使用：

```text
scripts/run_performance_benchmark.ps1
scripts/run_live_pipeline_benchmark.ps1
scripts/setup_wsl_usbipd.ps1
```

以下脚本是 Bash 脚本，适合在 Git Bash、WSL 或类似环境中使用：

```text
scripts/build_debug.sh
scripts/test_debug_unit.sh
scripts/install_debug.sh
scripts/launch_debug.sh
scripts/check_device_ready.sh
scripts/run_device_smoke.sh
scripts/run_device_live_smoke.sh
scripts/run_device_acceptance.sh
scripts/run_replay_smoke.sh
scripts/run_soft_acceptance.sh
scripts/audit_project.sh
```

最常用的 PowerShell 命令仍然是：

```powershell
.\gradlew.bat clean :app:testDebugUnitTest :app:assembleDebug
```

## Git 和文件管理规则

应该提交：

- `app/src/main/java/` 下的源码
- `app/src/test/java/` 下的测试
- `app/src/main/assets/mobile_bundle/` 下的当前模型包
- Gradle 配置和 Wrapper
- `scripts/` 下仍在使用的脚本
- 根目录 `README.md`

不应该提交：

- `local.properties`
- `.gradle/`
- `.kotlin/`
- `app/build/`
- 截图、日志、临时导出、历史测试结果
- 临时模型解压目录
- 个人规划文件或过程记录

如果需要重新清理本机构建产物，可以删除：

```text
.gradle/
.kotlin/
app/build/
```

这些目录会在下一次构建时自动生成。

## 常见问题排查

### 应用安装失败

先确认设备是否连接：

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
```

再确认是否已经构建出调试安装包：

```text
app/build/outputs/apk/debug/app-debug.apk
```

### 无法显示全局注视点

检查：

- 悬浮窗权限是否开启。
- 眼动跟踪前台服务是否已经启动。
- 开发者中心是否有推理帧率。
- `GazeOverlayService` 是否正常运行。

### 注视点不动

检查：

- 开发者中心的模型输入图像是否实时变化。
- 模型裸输出是否实时变化。
- `ray_valid` 是否持续有效。
- 注视点显示刷新率是否被错误限制。
- 滤波是否把变化过度压平。
- 校准补偿是否异常。

### 注视点抖动严重

检查：

- 固定相机画面时，模型裸输出是否仍然跳变。
- 关闭滤波后，裸输出和最终显示点的差异。
- 屏幕配置和相机外参是否正确。
- 人脸裁剪是否稳定。
- 光照、人脸角度、摄像头方向是否符合模型训练分布。

### 开发者中心数值异常

优先检查：

- `mobile_bundle_manifest.json` 是否指向正确模型。
- 模型输入尺寸是否与 `FaceImagePreprocessor.kt` 一致。
- 输入张量名称和输出张量名称是否与 ONNX 模型一致。
- 后处理是否假设了旧模型输出格式。

## 交接检查清单

新负责人接手时建议确认：

- 可以成功执行 `.\gradlew.bat clean :app:testDebugUnitTest :app:assembleDebug`。
- 可以把调试安装包安装到真机。
- 应用首次运行权限流程正常。
- 主界面、四个启动准备页面、校准页面、运行页面、注视输入、看护助手、开发者中心都能打开。
- 开发者中心能看到模型输入图像和模型裸输出。
- 未校准状态可以启动眼动跟踪。
- 完成五点校准后，最终注视点有合理变化。
- 清空校准后，应用能回到未校准运行状态。
- 横屏和竖屏下文字没有明显遮挡或压缩。
- Git 工作区干净，没有构建产物、日志或截图进入提交。
