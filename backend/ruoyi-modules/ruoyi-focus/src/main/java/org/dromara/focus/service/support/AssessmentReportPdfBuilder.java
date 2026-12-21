package org.dromara.focus.service.support;

import cn.hutool.core.util.StrUtil;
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
import org.dromara.focus.domain.vo.FocusAssessmentObservationVo;
import org.dromara.focus.domain.vo.FocusAssessmentReportDimensionVo;
import org.dromara.focus.domain.vo.FocusAssessmentReportVo;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

/**
 * 评估报告 PDF 生成器（F3.7 / V08）：A4，每页斜向水印（机构名 + 操作人 + 日期 + AI-IEP），
 * 固定含儿童脱敏信息、评估信息、结果、维度得分（雷达数据表）、优势 / 关注、
 * 专业观察记录、数据来源标识与合规声明。
 *
 * @author aiep-focus
 */
@Component
public class AssessmentReportPdfBuilder {

    private static final float WATERMARK_OPACITY = 0.14f;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 生成评估报告 PDF 字节 */
    public byte[] buildPdf(FocusAssessmentReportVo report, String watermark) {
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

            Paragraph title = new Paragraph("评估报告", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            String meta = "评估编号：" + str(report.getAssessmentNo()) + "　　框架版本：" + str(report.getFrameworkVersion())
                + "　　生成时间：" + fmt(report.getGeneratedAt());
            Paragraph metaPara = new Paragraph(meta, hintFont);
            metaPara.setAlignment(Element.ALIGN_CENTER);
            metaPara.setSpacingAfter(14f);
            document.add(metaPara);

            addHeading(document, headingFont, "一、儿童信息（脱敏）");
            addLine(document, bodyFont, "儿童编号：" + str(report.getChildNo()) + "　　姓名：" + str(report.getChildNameMask())
                + "　　性别：" + str(report.getChildGender()) + "　　出生日期：" + str(report.getChildBirthDate()));

            addHeading(document, headingFont, "二、评估信息");
            addLine(document, bodyFont, "评估类型：" + assessTypeLabel(report.getAssessType()) + "　　评估日期："
                + str(report.getAssessDate()) + "　　评估人：" + str(report.getAssessorName()));
            addLine(document, bodyFont, "复核人：" + str(report.getReviewerName()) + "　　复核时间：" + fmt(report.getReviewTime())
                + "　　提交时间：" + fmt(report.getSubmitTime()));
            addLine(document, bodyFont, "复核意见：" + str(report.getReviewComment()));
            addLine(document, bodyFont, "阈值版本：" + str(report.getThresholdVersionName()) + "（"
                + str(report.getThresholdVersionCode()) + "）　　校准状态："
                + ("1".equals(report.getThresholdCalibrated()) ? "已校准" : "未校准"));

            addHeading(document, headingFont, "三、评估结果");
            addLine(document, bodyFont, "总分：" + num(report.getTotalScore()) + "　　表现分布："
                + str(report.getDistributionLabel()) + "　　分级结论："
                + StrUtil.blankToDefault(report.getGradeLabel(), "阈值未校准，不予分级"));
            addLine(document, bodyFont, "合规声明：" + str(report.getDisclaimer()));

            addHeading(document, headingFont, "四、维度得分（雷达数据）");
            addLine(document, hintFont, "维度编码 | 维度名称 | 得分 / 满分 | 得分率 | 状态");
            for (FocusAssessmentReportDimensionVo dim : report.getDimensions()) {
                String status = Boolean.TRUE.equals(dim.getEvaluated()) ? "已评估" : "未评估";
                String ratio = dim.getRatio() == null ? "—" : dim.getRatio().stripTrailingZeros().toPlainString() + "%";
                addLine(document, bodyFont, str(dim.getDimensionCode()) + " | " + str(dim.getDimensionName()) + " | "
                    + (Boolean.TRUE.equals(dim.getEvaluated()) ? num(dim.getScore()) : "未评估") + " / "
                    + num(dim.getMaxScore()) + " | " + ratio + " | " + status);
            }

            addHeading(document, headingFont, "五、优势与关注项（中性措辞）");
            addLine(document, bodyFont, "优势项：" + str(report.getStrengths()));
            addLine(document, bodyFont, "关注项：" + str(report.getConcerns()));

            addHeading(document, headingFont, "六、专业观察记录（与自动计分分开展示）");
            addLine(document, bodyFont, "观察补充：" + str(report.getObservationNote()));
            List<FocusAssessmentObservationVo> observations = report.getObservations();
            if (observations == null || observations.isEmpty()) {
                addLine(document, hintFont, "（本次评估未录入明细观察备注）");
            } else {
                int idx = 1;
                for (FocusAssessmentObservationVo obs : observations) {
                    addLine(document, bodyFont, idx + ". [" + str(obs.getDimensionName()) + " / "
                        + str(obs.getItemName()) + "｜结果等级 " + str(obs.getResultLevel()) + "｜来源 "
                        + str(obs.getDataSourceLabel()) + "] " + str(obs.getRemark()));
                    idx++;
                }
            }

            addHeading(document, headingFont, "七、数据来源标识");
            addLine(document, bodyFont, "评估主来源：" + str(report.getDataSourceLabel()) + "　　报告图例："
                + (report.getDataSourceLegend() == null || report.getDataSourceLegend().isEmpty()
                    ? "—" : String.join("、", report.getDataSourceLegend())));

            addHeading(document, headingFont, "八、合规声明");
            addLine(document, bodyFont, str(report.getDisclaimer()) + "。本报告用于教学与康复训练参考，如对儿童发展有疑问请咨询专业医生。");

            Paragraph footer = new Paragraph("本报告由 AI-IEP 系统生成，每页含水印「" + StrUtil.blankToDefault(watermark, "—") + "」。",
                hintFont);
            footer.setSpacingBefore(14f);
            document.add(footer);
            document.close();
        } catch (Exception e) {
            throw new ServiceException("评估报告 PDF 生成失败：" + e.getMessage());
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

    private String str(Object value) {
        return value == null || StrUtil.isBlank(String.valueOf(value)) ? "—" : String.valueOf(value);
    }

    private String num(Object value) {
        return value == null ? "—" : String.valueOf(value);
    }

    private String assessTypeLabel(String assessType) {
        if (assessType == null) {
            return "—";
        }
        return switch (assessType) {
            case "1" -> "基线评估";
            case "2" -> "阶段评估";
            case "3" -> "复评";
            default -> assessType;
        };
    }

    private String fmt(Date date) {
        if (date == null) {
            return "—";
        }
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault()).format(DATE_TIME);
    }

    /** 每页斜向水印（机构名 + 操作人 + 日期 + AI-IEP） */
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
