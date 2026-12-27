# 每日提问（Daily Questions）

一个安静的纯本地安卓应用：每天给自己提几个问题，明确当天的目标；再写一篇自由文字的每日回顾。

## 功能

- **为明天准备问题**：首页永远展示“明天”的问题，方便前一晚想清楚第二天的目标
  - 默认三问，可增删改、上下排序；问题数量不限，允许删到 0 个
  - 问题按日期归属：今晚准备的问题就是明天的，到了第二天自动成为当天的问题
  - 「恢复默认三问」只替换明天的问题，其他日期和历史回顾不受影响
- **每日回顾**：每天一篇自由文字（按当天记录，与问题分开）
  - 输入即时写入数据库，显示「保存中 / 已保存 / 保存失败」
  - 删除需明确确认
  - 跨天不打断正在编辑的内容：回到前台时提示「新的一天已开始」，由你决定何时切换
- **历史**：按日期倒序浏览每天的记录
  - 每条显示那天的题目和回顾摘要，并用标签标出是「问题」还是「回顾」
  - 点进任意一天，查看那天准备的全部问题与回顾全文
  - 没有任何记录的日期不会出现
- **外观**：跟随系统 / 浅色 / 深色三选一，立即生效并在重启后保留
- **每日提醒**：默认关闭；开启时才申请通知权限
  - 每天约 HH:mm 提醒（`setAndAllowWhileIdle`，非精确，系统省电策略下可能有几分钟延迟）
  - 开机、系统时间、时区变化后自动重排
- **导入导出**
  - **JSON 完整备份**：可重新导入，包含问题、回顾和提醒设置
  - **导入默认合并**：同一天保留 `updatedAt` 较新的版本，本机独有内容不删除；可选「覆盖」，需在预览页明确选择
  - 导入在数据库事务内完成，失败整体回滚；校验版本、日期、长度，损坏文件不会写入一半
  - 导入时可选是否恢复提醒设置；若备份中提醒开启但本机无通知权限，不会静默开启
  - **Markdown 导出**：便于阅读和存档，只读，不可作为导入文件

## 隐私

- 应用**不申请网络权限**，不接入统计或第三方 SDK
- 关闭了 Android 自动备份与设备迁移（`allowBackup=false` + `data_extraction_rules`），数据只在本机，迁移请使用 JSON 导出
- 导出的文件未加密，请妥善保管

## 技术栈

Kotlin · Jetpack Compose (Material 3) · Room · DataStore · Navigation Compose · kotlinx.serialization · 手动依赖注入。
`minSdk 26` / `targetSdk 36`，JDK 17+。

## 构建

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home   # 本机 JDK 21 为例
./gradlew assembleDebug          # 输出 app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # 单元测试
```

> `gradle.properties` 中写入了本机代理（127.0.0.1:7897），换机器构建时请删除对应 `systemProp` 配置。
> `local.properties` 也需要按本机 Android SDK 路径调整。

## 结构

```
app/src/main/java/com/wenbo/dailyquestions/
├── data/       # Room 实体/DAO/数据库、仓库、DataStore 设置
├── domain/     # 日期抽象、默认问题
├── backup/     # JSON 备份格式与合并、导入导出、Markdown 导出
├── reminder/   # 每日提醒调度与通知
├── ui/         # today / review / settings / components / theme
├── MainActivity.kt
└── DailyQuestionsApp.kt
```
