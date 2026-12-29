# 古文拾光安卓版 · 第三方组件与来源

[PolyForm Noncommercial License 1.0.0](LICENSE) 仅适用于本项目有权按该许可提供的部分。学习材料中的单独授权见 [NOTICE](NOTICE)。下列组件、图标和模型各自适用上游许可。本页列出来源与核对方法，题库和译注的来源另见 [项目说明](README.md)。

## Android 构建依赖

[应用构建脚本](app/build.gradle) 默认从 Maven Central 读取固定版本的 AAR。若本地已有相同版本的文件，可按下表的名称放在 `app/libs`，Gradle 会优先使用对应本地文件。源码包不附带 AAR。表中链接指向 Maven Central 对应版本的发布目录。

| 可选本地文件 | 上游组件 | 许可与声明 |
| --- | --- | --- |
| `app/libs/ort.aar` | [ONNX Runtime Android 1.24.3](https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.24.3/) | [MIT](app/src/main/assets/ort.txt) 和 [第三方声明](app/src/main/assets/ort-notices.txt)，与 [上游 v1.24.3](https://github.com/microsoft/onnxruntime/tree/v1.24.3) 的对应文件一致 |

## 图标、注音与文字识别字典

- [Android 矢量图标](app/src/main/res/drawable) 中，除 seal、ic_codeprofile、ic_openprofile、ic_videospace 和 ic_search 以外的 28 个图标由 [Lucide](https://lucide.dev/) 图形数据转换而来。转换时调整了线宽和路径表达方式。保留 [Lucide 与 Feather 的 ISC 和 MIT 声明](app/src/main/assets/lucide.txt)。
- 拼音初稿使用 [pypinyin 0.56.0](https://pypi.org/project/pypinyin/0.56.0/) 生成，并按语境校订。工程保留 [MIT 许可](app/src/main/assets/pypinyin.txt)。
- [识别字典](app/src/main/assets/dict.json) 提取自 PaddlePaddle 文字识别模型的 [inference.yml](https://huggingface.co/PaddlePaddle/PP-OCRv5_mobile_rec_onnx/blob/ed152b8b495f84de93cda5709d768548a9127622/inference.yml)。构建数据时将字符表转换为 JSON 数组，并在前后添加空白占位项。

## 单独获取的离线模型

模型权重不随源码仓库和 APK 一同提供。用户可下载或从本地导入。[模型清单](app/src/main/assets/models.json) 列出了下载地址、文件大小和 SHA-256。以下许可标识来自各模型发布页或对应提交的元数据，不涵盖训练语料、其他版本或第三方镜像。

| 清单文件名 | 上游模型 | 发布页许可标识 |
| --- | --- | --- |
| `rec.onnx` | [PaddlePaddle · PP-OCRv5 mobile rec ONNX](https://huggingface.co/PaddlePaddle/PP-OCRv5_mobile_rec_onnx/tree/ed152b8b495f84de93cda5709d768548a9127622) | Apache 2.0 |
| `det.onnx` | [PaddlePaddle · PP-OCRv5 mobile det ONNX](https://huggingface.co/PaddlePaddle/PP-OCRv5_mobile_det_onnx/tree/e6f4fa85f00e168c862bc462aebca69eef9b3d3d) | Apache 2.0 |

如另行发布离线资源包，请按其实际包含的文件核对来源、许可和声明。

## 构建工具与完整性核对

[Gradle Wrapper 配置](gradle/wrapper/gradle-wrapper.properties) 指向 Gradle 9.3.1。两个启动脚本保留上游版权与许可头，Wrapper JAR 内含 `META-INF/LICENSE` 和 Apache 2.0 许可标识。可在 [Gradle 官方校验值](https://gradle.org/release-checksums/) 中核对。项目使用的 Android Gradle Plugin 版本见 [根构建脚本](build.gradle)。

下表记录本次核对时工程文件的 SHA-256。升级依赖后，请一并更新校验值及许可声明。

| 文件 | SHA-256 |
| --- | --- |
| `app/libs/ort.aar` | `67397e4a970e75617f765d2015ceaf911917e1d822276cfb5792744e8085cbce` |
| `gradle/wrapper/gradle-wrapper.jar` | `b3a875ddc1f044746e1b1a55f645584505f4a10438c1afea9f15e92a7c42ec13` |
