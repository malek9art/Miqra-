package com.example.utils

import com.example.data.local.entities.ParticipantEntity
import com.example.data.local.entities.RaffleEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportUtils {

    /**
     * Generates a CSV representation of raffle participants or winners.
     */
    fun generateCSV(participants: List<ParticipantEntity>): String {
        val csv = StringBuilder()
        csv.append("ID,الاسم (Name),الهاتف (Phone),البريد الإلكتروني (Email),المصدر (Source),الحالة (Status),حالة الفوز (Winner)\n")
        for (p in participants) {
            val status = if (p.isDisqualified) "مستبعد" else "نشط"
            val winner = if (p.isWinner) "فائز (الترتيب: ${p.winnerRank})" else "لم يفز"
            csv.append("${p.id},\"${p.name}\",\"${p.phone}\",\"${p.email}\",\"${p.source}\",\"$status\",\"$winner\"\n")
        }
        return csv.toString()
    }

    /**
     * Generates a beautifully formatted shareable text summary of the raffle results.
     */
    fun generateShareSummaryText(
        raffle: RaffleEntity,
        winners: List<ParticipantEntity>,
        storeName: String
    ): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dateStr = sdf.format(Date(raffle.completedAt ?: raffle.drawDateTime))

        val text = StringBuilder()
        text.append("🏆 *قرعة علنية شفافة من: $storeName* 🏆\n\n")
        text.append("📢 *اسم السحب:* ${raffle.title}\n")
        text.append("🎁 *الجائزة:* ${raffle.prizeName}\n")
        text.append("📅 *تاريخ ووقت السحب:* $dateStr\n")
        text.append("🔢 *عدد المشاركين الإجمالي:* ${winners.size + 1} مشارك\n")
        text.append("🛡️ *رمز التحقق والنزاهة (Verification Seed):*\n`${raffle.seedHash.take(16)}...`\n")
        text.append("---------------------------------\n\n")
        text.append("🎉 *أسماء الفائزين المبارك لهم:* 🎉\n")
        
        if (winners.isEmpty()) {
            text.append("لا يوجد فائزون بعد.\n")
        } else {
            for (w in winners) {
                text.append("🏅 *المركز ${w.winnerRank}:* ${w.name}\n")
                if (w.phone.isNotEmpty()) {
                    val maskedPhone = if (w.phone.length > 5) w.phone.take(4) + "****" + w.phone.takeLast(2) else w.phone
                    text.append("📱 *الهاتف:* $maskedPhone\n")
                }
                text.append("\n")
            }
        }
        text.append("---------------------------------\n")
        text.append("💡 تم سحب هذه القرعة بأمان ونزاهة تامة عبر تطبيق *مِقْرَاع*.\n")
        text.append("🔗 يمكنك التحقق من نزاهة النتيجة عبر رمز الـ Hash المرفق.")
        return text.toString()
    }

    /**
     * Generates a clean HTML report for printing or PDF export.
     */
    fun generateHTMLReport(
        raffle: RaffleEntity,
        winners: List<ParticipantEntity>,
        allParticipants: List<ParticipantEntity>,
        storeName: String
    ): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dateStr = sdf.format(Date(raffle.completedAt ?: raffle.drawDateTime))

        val winnersListHtml = StringBuilder()
        for (w in winners) {
            winnersListHtml.append("""
                <tr>
                    <td style="padding: 10px; border-bottom: 1px solid #ddd; font-weight: bold;">المركز ${w.winnerRank}</td>
                    <td style="padding: 10px; border-bottom: 1px solid #ddd;">${w.name}</td>
                    <td style="padding: 10px; border-bottom: 1px solid #ddd;">${w.phone}</td>
                    <td style="padding: 10px; border-bottom: 1px solid #ddd;">${w.email}</td>
                </tr>
            """.trimIndent())
        }

        return """
            <!DOCTYPE html>
            <html dir="rtl" lang="ar">
            <head>
                <meta charset="UTF-8">
                <title>تقرير سحب قرعة مِقْرَاع</title>
                <style>
                    body { font-family: 'system-ui', -apple-system, sans-serif; padding: 20px; color: #1e293b; background-color: #f8fafc; }
                    .container { max-width: 800px; margin: 0 auto; background: #ffffff; padding: 30px; border-radius: 12px; box-shadow: 0 4px 6px -1px rgb(0 0 0 / 0.1); }
                    .header { text-align: center; border-bottom: 3px double #4c1d95; padding-bottom: 20px; margin-bottom: 25px; }
                    .header h1 { color: #4c1d95; margin: 0; font-size: 28px; }
                    .header p { color: #64748b; margin: 5px 0 0 0; }
                    .section { margin-bottom: 25px; }
                    .section h3 { color: #1e1b4b; border-right: 4px solid #4c1d95; padding-right: 10px; margin-bottom: 15px; }
                    .info-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 15px; background: #f1f5f9; padding: 15px; border-radius: 8px; }
                    .info-item { font-size: 14px; }
                    .info-item strong { color: #4c1d95; }
                    table { width: 100%; border-collapse: collapse; margin-top: 15px; }
                    th { background-color: #4c1d95; color: white; padding: 10px; text-align: right; }
                    .badge { display: inline-block; padding: 4px 8px; background: #dcfce7; color: #15803d; border-radius: 9999px; font-size: 12px; font-weight: bold; }
                    .hash-box { background: #0f172a; color: #38bdf8; padding: 12px; border-radius: 6px; font-family: monospace; font-size: 13px; word-break: break-all; margin-top: 5px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>مِقْرَاع - تقرير سحب قرعة علنية</h1>
                        <p>صادر عن متجر: $storeName</p>
                    </div>
                    
                    <div class="section">
                        <h3>تفاصيل السحب</h3>
                        <div class="info-grid">
                            <div class="info-item"><strong>اسم السحب:</strong> ${raffle.title}</div>
                            <div class="info-item"><strong>اسم الجائزة:</strong> ${raffle.prizeName}</div>
                            <div class="info-item"><strong>تاريخ السحب:</strong> $dateStr</div>
                            <div class="info-item"><strong>عدد المشاركين:</strong> ${allParticipants.size} مشارك</div>
                            <div class="info-item"><strong>حالة السحب:</strong> <span class="badge">مكتمل وموثق</span></div>
                            <div class="info-item"><strong>طريقة الاختيار:</strong> SecureRandom (Provably Fair)</div>
                        </div>
                    </div>

                    <div class="section">
                        <h3>الفائزون المعتمدون</h3>
                        <table>
                            <thead>
                                <tr>
                                    <th style="border-radius: 0 8px 0 0;">المركز</th>
                                    <th>الاسم</th>
                                    <th>الهاتف</th>
                                    <th style="border-radius: 8px 0 0 0;">البريد الإلكتروني</th>
                                </tr>
                            </thead>
                            <tbody>
                                $winnersListHtml
                            </tbody>
                        </table>
                    </div>

                    <div class="section">
                        <h3>أدلة النزاهة والتحقق الرياضي</h3>
                        <p style="font-size: 13px; color: #64748b; margin-bottom: 5px;">
                            تم إجراء القرعة باستخدام بروتوكول عشوائي مشفر لا يمكن التلاعب به أو التنبؤ بنتائجه. 
                            الرمز التعريفي الفريد (Seed Value) المستخدم في عملية السحب هو:
                        </p>
                        <div class="hash-box">
                            Seed: ${raffle.seedHash}
                        </div>
                        <p style="font-size: 13px; color: #64748b; margin-top: 10px; margin-bottom: 5px;">
                            توقيع سلامة النتيجة (Verification Integrity Hash):
                        </p>
                        <div class="hash-box">
                            Verification Hash: ${raffle.verificationHash}
                        </div>
                    </div>

                    <div style="text-align: center; margin-top: 35px; font-size: 12px; color: #94a3b8; border-top: 1px solid #e2e8f0; padding-top: 15px;">
                        تم توليد هذا التقرير وتوثيقه تلقائياً عبر تطبيق مِقْرَاع للقرعات العلنية الشفافة والنزيهة.
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()
    }
}
