package org.dromara.focus.service.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfGState;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import org.dromara.common.core.exception.ServiceException;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 儿童档案包生成器（F2.6 / AC-18）：PDF（每页水印：机构名 + 导出时间 + 操作人 + 「AI-IEP」）+ JSON 打包为 ZIP。
 *
 * @author aiep-focus
 */
@Component
public class ChildArchivePackageBuilder {

    /** 水印填充透明度 */
    private static final float WATERMARK_OPACITY = 0.14f;

    /**
     * 生成档案包 ZIP 临时文件（调用方负责上传 OSS 后删除临时目录）。
     *
     * @param childNo   儿童编号（用于文件名）
     * @param archive   档案包数据（JSON 结构）
     * @param watermark 水印文本
     */
    public File buildZip(String childNo, Map<String, Object> archive, String watermark) throws IOException {
        byte[] pdf = buildPdf(archive, watermark);
        byte[] json = JSONUtil.toJsonPrettyStr(archive).getBytes(StandardCharsets.UTF_8);
        File tmpDir = Files.createTempDirectory("focus-child-archive-").toFile();
        File zip = new File(tmpDir, "child-archive-" + childNo + ".zip");
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zip), StandardCharsets.UTF_8)) {
            String base = "儿童档案_" + childNo;
            zos.putNextEntry(new ZipEntry(base + ".pdf"));
            zos.write(pdf);
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry(base + ".json"));
            zos.write(json);
            zos.closeEntry();
        }
        return zip;
    }

    /** 删除生成的临时文件 / 目录（静默失败） */
    public void cleanup(File zip) {
        if (zip == null) {
            return;
        }
        try {
            File dir = zip.getParentFile();
            if (zip.exists()) {
                zip.delete();
            }
            if (dir != null && dir.getName().startsWith("focus-child-archive-")) {
                dir.delete();
            }
        } catch (Exception ignored) {
            // 临时文件清理失败不影响业务
        }
    }

    /** 生成 PDF 字节（A4，含每页斜向水印） */
    @SuppressWarnings("unchecked")
    public byte[] buildPdf(Map<String, Object> archive, String watermark) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 46, 46, 54, 54);
        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            BaseFont baseFont = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.NOT_EMBEDDED);
            writer.setPageEvent(new WatermarkPageEvent(baseFont, watermark));
            document.open();

            Font titleFont = new Font(baseFont, 18, Font.BOLD, new Color(50, 50, 50));
            Font headingFont = new Font(baseFont, 12, Font.BOLD, new Color(40, 40, 40));
            Font bodyFont = new Font(baseFont, 10, Font.NORMAL, new Color(30, 30, 30));
            Font hintFont = new Font(baseFont, 9, Font.NORMAL, new Color(110, 110, 110));

            Paragraph title = new Paragraph("儿童档案包", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            String meta = "机构：" + str(archive.get("orgName")) + "　　导出时间：" + str(archive.get("exportedAt"))
                + "　　操作人：" + str(archive.get("operator")) + "　　标识：AI-IEP";
            Paragraph metaPara = new Paragraph(meta, hintFont);
            metaPara.setAlignment(Element.ALIGN_CENTER);
            metaPara.setSpacingAfter(14f);
            document.add(metaPara);

            Map<String, Object> child = asMap(archive.get("child"));
            addHeading(document, headingFont, "一、基本信息");
            addLine(document, bodyFont, "儿童编号：" + v(child, "childNo") + "　　姓名：" + v(child, "name")
                + "　　性别：" + v(child, "gender") + "　　出生日期：" + v(child, "birthDate"));
            addLine(document, bodyFont, "证件类型：" + v(child, "certType") + "　　证件号：" + v(child, "certNoMask")
                + "　　障碍类别：" + v(child, "disabilityTags"));
            addLine(document, bodyFont, "监护人：" + v(child, "guardianNameMask") + "（" + v(child, "guardianRelation")
                + "）　　手机号：" + v(child, "guardianPhoneMask"));
            addLine(document, bodyFont, "归属部门：" + v(child, "deptName") + "　　班级：" + v(child, "className")
                + "　　主责教师/治疗师：" + v(child, "primaryUserName"));
            addLine(document, bodyFont, "状态：" + v(child, "status") + "　　同意状态：" + v(child, "consentStatus")
                + "　　救助资格：" + v(child, "rescueEligible") + "　　来源：" + v(child, "source"));
            addLine(document, bodyFont, "入训日期：" + v(child, "intakeDate") + "　　结案原因：" + v(child, "closeReason")
                + "　　结案时间：" + v(child, "closeTime") + "　　归档时间：" + v(child, "archiveTime"));
            addLine(document, bodyFont, "备注：" + v(child, "remark"));

            addHeading(document, headingFont, "二、知情同意");
            addList(document, bodyFont, hintFont, asList(archive.get("consents")),
                m -> v(m, "consentNo") + "｜类型 " + v(m, "consentType") + "｜范围位 " + v(m, "scope")
                    + "｜签署 " + v(m, "signTime") + "｜有效期至 " + v(m, "expireDate") + "｜状态 " + v(m, "status"));

            addHeading(document, headingFont, "三、历次评估");
            addList(document, bodyFont, hintFont, asList(archive.get("assessments")),
                m -> v(m, "assessmentNo") + "｜类型 " + v(m, "assessType") + "｜日期 " + v(m, "assessDate")
                    + "｜状态 " + v(m, "status") + "｜总分 " + v(m, "totalScore"));

            addHeading(document, headingFont, "四、历次计划及版本");
            addList(document, bodyFont, hintFont, asList(archive.get("plans")),
                m -> v(m, "planNo") + "｜类型 " + v(m, "planType") + "｜版本 v" + v(m, "versionNo")
                    + "｜状态 " + v(m, "status") + "｜周期 " + v(m, "cycleStart") + " 至 " + v(m, "cycleEnd"));

            addHeading(document, headingFont, "五、训练记录汇总");
            Map<String, Object> training = asMap(archive.get("trainingSummary"));
            addLine(document, bodyFont, "训练场次：" + v(training, "count") + " 场　　累计时长："
                + v(training, "totalMinutes") + " 分钟　　完成：" + v(training, "completed")
                + " 场　　中止：" + v(training, "aborted") + " 场");

            addHeading(document, headingFont, "六、历次阶段报告");
            addList(document, bodyFont, hintFont, asList(archive.get("reports")),
                m -> v(m, "reportNo") + "｜类型 " + v(m, "reportType") + "｜状态 " + v(m, "status")
                    + "｜周期 " + v(m, "periodStart") + " 至 " + v(m, "periodEnd") + "｜签发 " + v(m, "signedAt")
                    + "｜导出 " + v(m, "exportCount") + " 次");
            List<Map<String, Object>> reportSummaries = asList(archive.get("reportSummaries"));
            if (!reportSummaries.isEmpty()) {
                addLine(document, hintFont, "报告关键结论摘要：");
                addList(document, bodyFont, hintFont, reportSummaries,
                    m -> v(m, "reportNo") + "｜趋势 " + v(m, "trend") + "｜平均表现 " + v(m, "baseAvgRatio")
                        + "% → " + v(m, "currentAvgRatio") + "%｜目标达成 " + v(m, "goalAchieved") + " 项（有进步 "
                        + v(m, "goalPartial") + " 项，共 " + v(m, "goalTotal") + " 项）｜训练 " + v(m, "trainingSessions")
                        + " 场 / " + v(m, "trainingMinutes") + " 分钟｜建议 " + StrUtil.subPre(v(m, "suggestions"), 120)
                        + "｜合规声明 " + StrUtil.subPre(v(m, "disclaimer"), 80));
            }

            addHeading(document, headingFont, "七、会议纪要");
            addList(document, bodyFont, hintFont, asList(archive.get("meetings")),
                m -> v(m, "meetingNo") + "｜时间 " + v(m, "meetingTime") + "｜地点 " + v(m, "place")
                    + "｜纪要 " + v(m, "minutes"));

            addHeading(document, headingFont, "八、阶段评量");
            addList(document, bodyFont, hintFont, asList(archive.get("stageReviews")),
                m -> v(m, "reviewNo") + "｜计划版本 v" + v(m, "planVersion") + "｜评量日期 " + v(m, "reviewDate")
                    + "｜状态 " + v(m, "status") + "｜达成率 " + v(m, "overallRate"));

            addHeading(document, headingFont, "九、签字记录");
            addList(document, bodyFont, hintFont, asList(archive.get("signRecords")),
                m -> v(m, "type") + "｜单号 " + v(m, "bizNo") + "｜签字人 " + v(m, "signer")
                    + "｜时间 " + v(m, "signTime"));

            Paragraph footer = new Paragraph("本档案包由 AI-IEP 系统生成，含水印「" + StrUtil.blankToDefault(watermark, "—") + "」。",
                hintFont);
            footer.setSpacingBefore(14f);
            document.add(footer);
            document.close();
        } catch (Exception e) {
            throw new ServiceException("档案包 PDF 生成失败：" + e.getMessage());
        }
        return out.toByteArray();
    }

    private void addHeading(Document document, Font font, String text) throws Exception {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(10f);
        p.setSpacingAfter(4f);
        document.add(p);
    }

    private void addLine(Document document, Font font, String text) throws Exception {
        Paragraph p = new Paragraph(text, font);
        p.setLeading(16f);
        document.add(p);
    }

    private void addList(Document document, Font bodyFont, Font hintFont, List<Map<String, Object>> rows,
                         Function<Map<String, Object>, String> lineFn) throws Exception {
        if (rows.isEmpty()) {
            addLine(document, hintFont, "（无记录）");
            return;
        }
        int idx = 1;
        for (Map<String, Object> row : rows) {
            addLine(document, bodyFont, idx + ". " + lineFn.apply(row));
            idx++;
        }
    }

    private String str(Object value) {
        return value == null || StrUtil.isBlank(String.valueOf(value)) ? "—" : String.valueOf(value);
    }

    private String v(Map<String, Object> map, String key) {
        return map == null ? "—" : str(map.get(key));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asList(Object value) {
        return value instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

    /** 每页斜向水印（机构名 + 导出时间 + 操作人 + 「AI-IEP」） */
    private static class WatermarkPageEvent extends PdfPageEventHelper {

        private final BaseFont baseFont;
        private final String watermark;

        WatermarkPageEvent(BaseFont baseFont, String watermark) {
            this.baseFont = baseFont;
            this.watermark = watermark;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContentUnder();
            canvas.saveState();
            PdfGState gs = new PdfGState();
            gs.setFillOpacity(WATERMARK_OPACITY);
            canvas.setGState(gs);
            Font font = new Font(baseFont, 16, Font.NORMAL, new Color(120, 120, 120));
            float x = (document.left() + document.right()) / 2;
            float y = (document.top() + document.bottom()) / 2;
            ColumnText.showTextAligned(canvas, Element.ALIGN_CENTER, new Phrase(watermark, font), x, y, 32f);
            canvas.restoreState();
        }
    }
}