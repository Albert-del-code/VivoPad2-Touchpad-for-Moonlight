# VivoPad2 Touchpad for Moonlight

[English](README.md)

买 vivo Pad2 的原装磁吸键盘，本来是想出门只带平板，用 Moonlight 远程连电脑。结果串流和键盘都挺好，触控板却不太行：双指滑动变成了框选文字，拖动也不正常。

折腾了一圈，最后在 Moonlight Touchpad Edition 的基础上改了一版，直接读取触控板的原始输入，在平板端处理手势。电脑端照常用 Sunshine 就行，不用再装别的输入转发工具。

## 现在能用的手势

- 移动光标、单指轻点左键、双指轻点右键
- 按住拖动、双击后拖动
- 双指横向、纵向滚动，识别为滚动后不会继续移动光标
- 慢慢滑可以精细滚动，快速一划有惯性，再碰触控板就能停下来

## 测试环境

我目前用的是 vivo Pad2（OriginOS / Android 15）、原装 vivo Smart Keyboard 2（`245a:8276`），电脑是 Windows 11 家庭版 + Sunshine。

其他平板或键盘暂时没测过。读取器只匹配已知型号的触控板，需要 ADB shell 有读取权限；在我的设备上不需要 root，也不用改 SELinux。

## 怎么安装

目前仓库只提供源码。先按照 [BUILD.md](BUILD.md) 用指定版本的上游 APK 构建并签名。

1. 电脑装好 [Sunshine](https://github.com/LizardByte/Sunshine)、ADB（Android Platform-Tools）和 Python 3。
2. 平板开启 USB 调试，插数据线连接电脑并授权。
3. 构建完成后，在 `dist/` 里双击 `Install.cmd`；macOS/Linux 则运行 `python3 device.py install`。
4. 打开改版 Moonlight，配对电脑后进入 Desktop 串流。
5. 运行 `Check.cmd`（或 `python3 device.py check`），看到 `RAW CONNECTED` 后试一下手势，正常就可以拔线了。

平板重启后，需要再连一次 USB，运行 `Activate.cmd` 或 `python3 device.py activate`。想停止读取器就运行 `Stop.cmd` 或 `python3 device.py stop`。

改版和原来的 Moonlight 可以共存。以后更新记得用同一把签名密钥，否则没法直接覆盖安装。

## 其他

手势处理在 [`adapter/`](adapter/)，底层读取器在 [`native/`](native/)。如果想适配别的键盘，可以参考 [BUILD.md](BUILD.md) 和 [SECURITY.md](SECURITY.md)。欢迎在 Issues 里交流，说明平板型号、系统版本和键盘 VID/PID 就好，不需要上传原始按键日志。

感谢 [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) 和 wyc0820 的 [Moonlight Touchpad Edition v0.1.4](https://github.com/wyc0820/moonlight-touchpad-edition/releases/tag/v0.1.4-touchpad)。项目使用 [GPL-3.0](LICENSE) 许可证。
