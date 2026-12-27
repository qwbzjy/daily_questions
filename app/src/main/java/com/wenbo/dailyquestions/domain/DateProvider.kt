package com.wenbo.dailyquestions.domain

import java.time.LocalDate

/** 抽取出来的“今天”来源，方便测试。 */
fun interface DateProvider {
    fun today(): LocalDate
}

object SystemDateProvider : DateProvider {
    override fun today(): LocalDate = LocalDate.now()
}

/** 默认的每日三问：前一晚用来明确明天要达成的目标。 */
val DefaultQuestions: List<String> = listOf(
    "明天最重要的目标是什么？",
    "为什么这个目标值得我投入时间？",
    "明天我能完成的第一步是什么？",
)
