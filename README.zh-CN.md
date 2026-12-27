# VivoPad2 Touchpad for Moonlight

[English](README.md) · GPL-3.0

面向 vivo Pad2 原装磁吸键盘的 Moonlight/Sunshine 非官方触控板适配项目，主要解决远程办公时光标、按键、拖动及滚动的兼容问题。V2.6 是原设备实测手感已接受的版本，公开版仅移除了不必要的详细触控事件调试输出，并整理了可复用的构建和安装流程。

## 功能

- 单指移动光标、轻点左键、按压拖动。
- 双指轻点右键、双指横向和纵向滚动。
- 双击后保持拖动。
- 慢滑精确、快滑自动加速，抬手自然减速；再次触碰可取消惯性。
- 双指手势识别后避免继续发送光标移动。
- 按设备实际坐标范围计算，支持自动/手动旋转方向。
- 不改 Sunshine，不改串流传输、画质编码或网络配置，不需要另装 Windows 输入转发工具。

## 兼容范围

目前验证：vivo Pad2 + vivo Smart Keyboard 2（245a:8276），OriginOS Android 15，Windows 11 Home + Sunshine。其他 vivo 平板、第三方键盘、其他 Android 版本或其它系统主机均未验证。

为了避免误读普通键盘，底层读取器仅匹配明确型号、VID/PID 和多点触控能力；新设备必须核实并显式扩展匹配条件。不要取消设备过滤。无需 root，不关闭 SELinux，也不会独占输入设备。如果系统不允许 ADB shell 读取对应触控板，则无法启用原始手势读取。

## 使用方式

**初始公开版提供源码，而不是个人签名 APK。** 按 [构建指南](BUILD.md) 生成自己的 APK 和底层读取器。

1. 电脑安装 [Sunshine](https://github.com/LizardByte/Sunshine)，平板开启 USB 调试，连接自己的电脑并授权。电脑需有 Android SDK Platform-Tools（adb）与 Python 3。
2. 在构建产物 `dist/` 中，Windows 双击 `Install.cmd`；macOS/Linux 可运行 `python3 device.py install`。
3. 在平板打开自定义 Moonlight，添加自己的电脑地址，按 Sunshine 的 PIN 完成配对。本项目的独立应用包名为 `com.limelight.vivopad2edition`，不删除其他 Moonlight。
4. 进入 Desktop 串流，运行 `Check.cmd` 或 `python3 device.py check`。出现 RAW CONNECTED 后测试触控板，再拔 USB。
5. 平板重启后使用 `Activate.cmd` 或 `python3 device.py activate` 重新启动读取器。需要停止时使用 `Stop.cmd` 或 `python3 device.py stop`。

后续 APK 应使用同一把本地签名密钥，才能直接覆盖并保留配对。如果签名不一致，勿轻易卸载已有版本。仅允许一个读取器实例运行。跨网络使用时可自行配置私有网络，例如 Tailscale；本项目没有硬编码电脑地址、不要求公开 Sunshine 端口。

## 说明

该项目只修改 Moonlight 客户端的适配层，不是平板原生驱动。原生桌面上的启动卡顿不属于本项目；Windows 各应用的滚动动画不同，不能保证与 Android 原生浏览器逐像素一致。

源码构建、开发测试见 [BUILD.md](BUILD.md)，安全边界见 [SECURITY.md](SECURITY.md)，版本见 [CHANGELOG.md](CHANGELOG.md)。

感谢 [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) 以及 wyc0820 的 [Moonlight Touchpad Edition v0.1.4](https://github.com/wyc0820/moonlight-touchpad-edition/releases/tag/v0.1.4-touchpad)。本项目遵循 [GPL-3.0](LICENSE)，保留原项目版权/许可证声明；发布者若另行分发二进制应提供相应的完整源码及必要构建信息。公开仓库不包含私人签名密钥、用户日志、设备网络信息、原作者收款图片或个人测试 APK。
