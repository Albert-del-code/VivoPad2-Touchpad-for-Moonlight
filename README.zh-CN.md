# vivo Pad2 触控板适配补丁

[English](README.md) · [构建指南](BUILD.md) · [更新日志](CHANGELOG.md)

为 [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) 添加 vivo 原装磁吸键盘的触控板支持。串流时可以双指滚动页面、轻点右键、拖动窗口和选中文字。手势在平板端处理，电脑端沿用现有的 [Sunshine](https://github.com/LizardByte/Sunshine) 配置。

目前仅支持 **vivo Pad2 + vivo Smart Keyboard 2**（`245a:8276`）。测试环境为 OriginOS（Android 15）和 Windows 11 家庭版。

> [!IMPORTANT]
> 触控板读取器通过 ADB 启动，无需 root。平板每次重启后都要连接电脑重新激活。激活后可以拔掉 USB 线。

## 安装

仓库提供源码和补丁。按[构建指南](BUILD.md)准备 [Moonlight Touchpad Edition v0.1.4](https://github.com/wyc0820/moonlight-touchpad-edition/releases/tag/v0.1.4-touchpad)，生成并签名 APK，同时编译 `vivopad-reader`。改版客户端可与原版 Moonlight 共存。

1. 在电脑上安装 Python 3 和 [Android Platform-Tools](https://developer.android.com/tools/releases/platform-tools)，确认终端能运行 `adb devices`。
2. 在平板上开启 USB 调试，连接电脑并授权。确认设备状态为 `device`。
3. 在构建生成的 `dist/` 目录中运行下表的安装命令。首次安装会自动激活读取器。
4. 在新客户端中配对电脑，进入 **Desktop** 串流，再检查连接状态。看到 `RAW CONNECTED` 后即可测试手势。

| 操作 | Windows | macOS / Linux |
| --- | --- | --- |
| 安装或更新 | `Install.cmd` | `python3 device.py install` |
| 重启后激活 | `Activate.cmd` | `python3 device.py activate` |
| 检查连接 | `Check.cmd` | `python3 device.py check` |
| 停止读取器 | `Stop.cmd` | `python3 device.py stop` |

更新时请沿用首次构建的签名密钥。

## 手势

| 触控板操作 | 远程桌面 |
| --- | --- |
| 单指滑动 | 移动指针 |
| 单指轻点 / 双指轻点 | 左键 / 右键 |
| 按住触控板滑动，或轻点两次、第二次不抬手直接滑动 | 拖动窗口或选中文字 |
| 双指上下或左右滑动 | 纵向或横向滚动 |
| 双指快速滑动后抬手 | 惯性滚动，再次触碰即可停止 |

## 为什么需要单独的读取器？

在这套设备上，双指滑动有时会被 Moonlight 当成按住左键拖动。即使能滚动，两根手指落下或抬起的时间稍有差异，也会产生一小段单指移动。连续翻几页，指针就可能移出原来的窗口。

[`vivopad-reader`](native/vivopad-reader.c) 从触控板读取触点数量、位置和按键状态。[`VivoGesture`](adapter/com/limelight/binding/input/vivopad/VivoGesture.java) 会暂存最初 34 毫秒的单指位移，给第二根手指留出落下的时间。双指滚动结束时，先抬起一根手指也不会带动指针。

读取器只匹配上述型号的触控板。若系统禁止 ADB shell 读取该设备，客户端会回退到默认鼠标输入。详见[权限与安全说明](SECURITY.md)。

## 许可

基于 [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) 和 [wyc0820/moonlight-touchpad-edition](https://github.com/wyc0820/moonlight-touchpad-edition)，按 [GPL-3.0](LICENSE) 发布。
