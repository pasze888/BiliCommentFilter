# Changelog

本文件格式遵循 Keep a Changelog，版本号遵循 Semantic Versioning。

## [Unreleased]

## [0.1.1] - 2026-12-02

### Added

- 支持按用户名子串过滤评论，匹配不区分大小写
- 支持按评论内容关键词过滤，内容包含关键词即隐藏
- 支持按评论作者等级过滤，可设置最低等级
- 提供模块设置界面，保存后自动同步到 LSPosed 配置

### Fixed

- 修复 MIUI/HyperOS 上模块设置无法传递到 B 站进程、过滤器始终使用默认值的问题
