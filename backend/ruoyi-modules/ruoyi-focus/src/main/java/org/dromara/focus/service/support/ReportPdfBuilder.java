package org.dromara.focus.service.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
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
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusReport;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * 阶段报告 PDF 生成器（F8.3 / F8.4 / T22 / V11）。
 *
 * <p>标准版保留完整专业信息；家长版为独立模板，去术语化，只保留家长可理解的结论与家庭建议，
 * 不展示儿童编号、评估 ID、计划编号等内部字段。两版均含每页水印（机构、导出时间、操作人、版本）和合规声明。</p>
 *
 * @author aiep-focus
 */
@Component
public class ReportPdfBuilder {

    private static final float WATERMARK_OPACITY = 0.14f;

    /** 生成报告 PDF 字节（mode: standard / parent） */
    public byte[] buildPdf(FocusReport report, JSONObject snapshot, String mode, String watermark) {
        boolean parent = "parent".equals(mode);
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
            if (parent) {
                buildParent(document, report, snapshot, watermark, titleFont, headingFont, bodyFont, hintFont);
            } else {
                buildStandard(document, report, snapshot, watermark, titleFont, headingFont, bodyFont, hintFont);
            }
            document.close();
        } catch (Exception e) {
            throw new ServiceException("报告 PDF 生成失败：" + e.getMessage());
        }
        return out.toByteArray();
    }

    private void buildStandard(Document document, FocusReport report, JSONObject snapshot, String watermark,
                               Font titleFont, Font headingFont, Font bodyFont, Font hintFont) throws Exception {
        JSONObject child = obj(snapshot, "child");
        JSONObject plan = obj(snapshot, "plan");
        JSONObject review = obj(snapshot, "review");
        JSONObject training = obj(snapshot, "training");
        JSONObject observations = obj(snapshot, "observations");
        JSONObject trendDetail = obj(snapshot, "trendDetail");
        JSONObject signature = obj(snapshot, "signature");

        addCentered(document, "阶段报告（标准版）", titleFont);
        addCentered(document, "报告编号：" + str(report.getReportNo()) + "　　报告类型："
            + reportTypeLabel(report.getReportType()) + "　　报告周期：" + str(report.getPeriodStart())
            + " 至 " + str(report.getPeriodEnd()), hintFont);
        document.add(new Paragraph(" ", hintFont));

        addHeading(document, headingFont, "一、基本信息");
        addLine(document, bodyFont, "儿童姓名：" + v(child, "name") + "　　儿童编号：" + v(child, "childNo")
            + "　　性别：" + v(child, "gender") + "　　出生日期：" + v(child, "birthDate"));
        addLine(document, bodyFont, "个别化计划：" + v(plan, "planNo") + " · V" + v(plan, "versionNo")
            + "　　阶段评量：" + v(review, "reviewNo") + "　　评量日期：" + v(review, "reviewDate")
            + "　　达成率：" + pct(review.get("overallRate")));
        addLine(document, bodyFont, "签发老师：" + v(signature, "signedBy") + "　　签发时间："
            + v(signature, "signedAt") + "　　快照生成时间：" + v(snapshot, "generatedAt"));

        addHeading(document, headingFont, "二、能力画像（基线 vs 当前）");
        addLine(document, hintFont, "能力维度 | 基线得分 | 当前得分 | 基线表现 | 当前表现 | 变化");
        JSONArray dims = arr(snapshot, "dimensions");
        if (dims == null || dims.isEmpty()) {
            addLine(document, hintFont, "（无维度数据）");
        } else {
            for (Object raw : dims) {
                if (!(raw instanceof JSONObject d)) {
                    continue;
                }
                addLine(document, bodyFont, str(d.get("dimensionName")) + " | " + num(d.get("baseScore"))
                    + " | " + num(d.get("currentScore")) + " | " + pct(d.get("baseRatio"))
                    + " | " + pct(d.get("currentRatio")) + " | " + signed(num(d.get("delta")), 2));
            }
            addLine(document, hintFont, "基线评估：" + assessmentNo(snapshot, "base")
                + "　　当前评估：" + assessmentNo(snapshot, "current"));
        }

        addHeading(document, headingFont, "三、目标达成逐项");
        JSONArray goals = arr(snapshot, "goalAchievement");
        if (goals == null || goals.isEmpty()) {
            addLine(document, hintFont, "（无目标达成数据）");
        } else {
            int idx = 1;
            for (Object raw : goals) {
                if (!(raw instanceof JSONObject g)) {
                    continue;
                }
                addLine(document, bodyFont, idx + ". " + str(g.get("goalNo")) + "｜" + str(g.get("goalDesc"))
                    + "｜" + str(g.get("dimensionName")) + "｜结果：" + str(g.get("achieveLabel"))
                    + "｜依据：" + str(g.get("basis")) + "｜建议：" + str(g.get("suggestion")));
                idx++;
            }
        }

        addHeading(document, headingFont, "四、训练统计与周期观察");
        addLine(document, bodyFont, "完成训练：" + trainingSessions(training) + " 场　　累计训练时长："
            + str(training.get("totalMinutes")) + " 分钟　　出勤率：" + pct(training.get("attendanceRate"))
            + "　　周期观察记录：" + nvl(observations.get("count"), 0) + " 条");
        JSONArray obsItems = observations == null ? null : observations.getJSONArray("items");
        if (obsItems == null || obsItems.isEmpty()) {
            addLine(document, hintFont, "（周期内暂无观察记录）");
        } else {
            int idx = 1;
            for (Object raw : obsItems) {
                if (!(raw instanceof JSONObject o)) {
                    continue;
                }
                addLine(document, bodyFont, idx + ". [" + str(o.get("obsTime")) + "｜" + sceneLabel(o.get("scene"))
                    + "｜" + dataSourceLabel(o.get("dataSource")) + "] " + str(o.get("content")));
                idx++;
            }
        }

        addHeading(document, headingFont, "五、趋势与建议");
        addLine(document, bodyFont, "基线平均表现：" + pct(trendDetail == null ? null : trendDetail.get("baseAvgRatio"))
            + "　　当前平均表现：" + pct(trendDetail == null ? null : trendDetail.get("currentAvgRatio"))
            + "　　趋势：" + str(snapshot.get("trend")) + "　　变化："
            + signed(num(trendDetail == null ? null : trendDetail.get("delta")), 2) + " 百分点（阈值 ±"
            + str(trendDetail == null ? null : trendDetail.get("threshold")) + "）");
        addLine(document, bodyFont, "建议：" + StrUtil.blankToDefault(snapshot.getStr("suggestions"),
            StrUtil.blankToDefault(report.getSuggestions(), "—")));
        if (StrUtil.isNotBlank(report.getRemark())) {
            addLine(document, bodyFont, "备注：" + report.getRemark());
        }

        addHeading(document, headingFont, "六、来源标识与合规声明");
        addLine(document, bodyFont, "数据来源：" + joinLegend(snapshot));
        addLine(document, bodyFont, "合规声明：" + StrUtil.blankToDefault(snapshot.getStr("disclaimer"),
            FocusConstants.REPORT_DISCLAIMER));
        addLine(document, hintFont, "本报告由 AI-IEP 系统生成，每页含水印「" + StrUtil.blankToDefault(watermark, "—") + "」。");
    }

    private void buildParent(Document document, FocusReport report, JSONObject snapshot, String watermark,
                             Font titleFont, Font headingFont, Font bodyFont, Font hintFont) throws Exception {
        JSONObject child = obj(snapshot, "child");
        JSONObject training = obj(snapshot, "training");
        JSONObject signature = obj(snapshot, "signature");

        addCentered(document, "成长报告（家长版）", titleFont);
        addCentered(document, "孩子：" + v(child, "name") + "　　报告周期：" + str(report.getPeriodStart())
            + " 至 " + str(report.getPeriodEnd()), hintFont);
        document.add(new Paragraph(" ", hintFont));

        addHeading(document, headingFont, "一、这段时间孩子的整体表现");
        addLine(document, bodyFont, parentTrendText(snapshot.getStr("trend")));

        addHeading(document, headingFont, "二、孩子的能力表现（家长可以这样理解）");
        JSONArray dims = arr(snapshot, "dimensions");
        if (dims == null || dims.isEmpty()) {
            addLine(document, hintFont, "老师还在继续观察孩子的表现。");
        } else {
            for (Object raw : dims) {
                if (!(raw instanceof JSONObject d)) {
                    continue;
                }
                addLine(document, bodyFont, str(d.get("dimensionName")) + "：刚开始「" + parentLevel(d.get("baseRatio"))
                    + "」→ 现在「" + parentLevel(d.get("currentRatio")) + "」");
            }
        }

        addHeading(document, headingFont, "三、目标完成情况");
        JSONArray goals = arr(snapshot, "goalAchievement");
        if (goals == null || goals.isEmpty()) {
            addLine(document, hintFont, "本阶段还没有需要向家长说明的目标。");
        } else {
            for (Object raw : goals) {
                if (!(raw instanceof JSONObject g)) {
                    continue;
                }
                addLine(document, bodyFont, str(g.get("goalDesc")) + "：" + parentAchieve(g.get("achieveLevel")));
            }
        }

        addHeading(document, headingFont, "四、本阶段的训练陪伴");
        addLine(document, bodyFont, "这段时间，孩子一共完成了 " + trainingSessions(training) + " 次训练，累计训练约 "
            + str(training.get("totalMinutes")) + " 分钟，出勤率约 " + pct(training.get("attendanceRate")) + "。");

        addHeading(document, headingFont, "五、给家长的建议");
        List<String> advices = parentAdvices(snapshot.getStr("suggestions"));
        int idx = 1;
        for (String advice : advices) {
            addLine(document, bodyFont, idx + ". " + advice);
            idx++;
        }

        addHeading(document, headingFont, "六、温馨提示与合规声明");
        String disclaimer = StrUtil.blankToDefault(snapshot.getStr("disclaimer"), FocusConstants.REPORT_DISCLAIMER);
        addLine(document, bodyFont, "合规声明：" + disclaimer + "。这份报告帮助家长了解孩子在训练中的表现，"
            + "不作为医学诊断依据；如对孩子的发展有疑问，请咨询专业医生。");
        addLine(document, hintFont, "签发老师：" + v(signature, "signedBy") + "　　签发时间：" + v(signature, "signedAt"));
        addLine(document, hintFont, "本报告由 AI-IEP 系统生成，每页含水印「" + StrUtil.blankToDefault(watermark, "—") + "」。");
    }

    private String parentTrendText(String trend) {
        if ("提高".equals(trend)) {
            return "和刚开始相比，孩子在不少方面都有进步，请继续鼓励孩子的每一点努力。";
        }
        if ("下降".equals(trend)) {
            return "和刚开始相比，有些方面还需要更多练习，我们一起陪孩子慢慢来。";
        }
        return "和刚开始相比，孩子整体表现比较稳定，继续保持就好。";
    }

    private String parentLevel(Object ratio) {
        BigDecimal n = decimal(ratio);
        if (n == null) {
            return "继续观察";
        }
        if (n.compareTo(new BigDecimal("80")) >= 0) {
            return "表现较好";
        }
        if (n.compareTo(new BigDecimal("60")) >= 0) {
            return "正在进步";
        }
        return "需要更多支持";
    }

    private String parentAchieve(Object level) {
        String lv = level == null ? "" : String.valueOf(level);
        return switch (lv) {
            case "1" -> "已经做到";
            case "2" -> "有进步，还需要多练习";
            case "3" -> "暂时还做不到，需要更多支持";
            case "4" -> "这次先不评价";
            default -> "老师还在观察";
        };
    }

    private List<String> parentAdvices(String suggestions) {
        List<String> list = new ArrayList<>();
        String family = "";
        if (StrUtil.isNotBlank(suggestions)) {
            int pos = suggestions.indexOf("四、家园配合");
            if (pos >= 0) {
                family = suggestions.substring(pos).replaceFirst("^四、家园配合[：:]?", "").trim();
            }
        }
        if (StrUtil.isNotBlank(family) && !containsJargon(family)) {
            list.add(StrUtil.subPre(family, 300));
        }
        list.add("多肯定孩子的努力和进步，少和别人比较。");
        list.add("每天抽出 10–15 分钟，陪孩子做喜欢的互动小游戏。");
        list.add("留意孩子的情绪和身体状态，有疑问及时和老师沟通。");
        return list;
    }

    private boolean containsJargon(String text) {
        for (String word : List.of("基线", "维度", "占比", "阈值", "得分", "百分比", "评量", "快照")) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private String assessmentNo(JSONObject snapshot, String role) {
        JSONArray arr = arr(snapshot, "assessments");
        if (arr == null) {
            return "—";
        }
        for (Object raw : arr) {
            if (raw instanceof JSONObject a && role.equals(a.getStr("role"))) {
                return str(a.get("assessmentNo"));
            }
        }
        return "—";
    }

    private String joinLegend(JSONObject snapshot) {
        JSONArray arr = arr(snapshot, "dataSourceLegend");
        if (arr == null || arr.isEmpty()) {
            return "—";
        }
        List<String> items = new ArrayList<>();
        for (Object o : arr) {
            if (o != null) {
                items.add(String.valueOf(o));
            }
        }
        return String.join("、", items);
    }

    private int trainingSessions(JSONObject training) {
        Object v = training.get("sessions");
        if (v == null) {
            v = training.get("sessionCount");
        }
        BigDecimal n = decimal(v);
        return n == null ? 0 : n.intValue();
    }

    private String reportTypeLabel(String type) {
        if (FocusConstants.REPORT_TYPE_CLOSURE.equals(type)) {
            return "结案报告";
        }
        if (FocusConstants.REPORT_TYPE_ASSESSMENT.equals(type)) {
            return "评估报告";
        }
        if (FocusConstants.REPORT_TYPE_PARENT.equals(type)) {
            return "家长版";
        }
        return "阶段报告";
    }

    private String sceneLabel(Object scene) {
        String s = scene == null ? "" : String.valueOf(scene);
        return switch (s) {
            case "1" -> "课堂";
            case "2" -> "训练";
            case "3" -> "家庭";
            default -> s.isBlank() ? "—" : s;
        };
    }

    private String dataSourceLabel(Object source) {
        String s = source == null ? "" : String.valueOf(source);
        return switch (s) {
            case "1" -> "真实采集";
            case "2" -> "专业观察";
            case "3" -> "演示模拟";
            default -> s.isBlank() ? "—" : s;
        };
    }

    private void addCentered(Document document, String text, Font font) throws Exception {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(4f);
        document.add(p);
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

    private JSONObject obj(JSONObject snapshot, String key) {
        if (snapshot == null) {
            return null;
        }
        Object v = snapshot.get(key);
        return v instanceof JSONObject o ? o : null;
    }

    private JSONArray arr(JSONObject snapshot, String key) {
        if (snapshot == null) {
            return null;
        }
        Object v = snapshot.get(key);
        return v instanceof JSONArray a ? a : null;
    }

    private String v(JSONObject o, String key) {
        return o == null ? "—" : str(o.get(key));
    }

    private String str(Object value) {
        return value == null || StrUtil.isBlank(String.valueOf(value)) ? "—" : String.valueOf(value);
    }

    private String nvl(Object value, Object fallback) {
        return value == null ? String.valueOf(fallback) : String.valueOf(value);
    }

    private String num(Object value) {
        if (value == null || StrUtil.isBlank(String.valueOf(value))) {
            return "—";
        }
        try {
            BigDecimal b = new BigDecimal(String.valueOf(value)).stripTrailingZeros();
            return b.toPlainString();
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }

    private String signed(String value, int scale) {
        if ("—".equals(value)) {
            return value;
        }
        try {
            BigDecimal b = new BigDecimal(value).setScale(scale, RoundingMode.HALF_UP);
            return (b.signum() > 0 ? "+" : "") + b.toPlainString();
        } catch (Exception e) {
            return value;
        }
    }

    private BigDecimal decimal(Object value) {
        if (value == null || StrUtil.isBlank(String.valueOf(value))) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }

    private String pct(Object value) {
        BigDecimal n = decimal(value);
        if (n == null) {
            return "—";
        }
        if (n.compareTo(BigDecimal.ONE) <= 0 && n.compareTo(BigDecimal.ZERO) >= 0) {
            n = n.multiply(new BigDecimal("100"));
        }
        return n.setScale(1, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    /** 每页斜向水印（机构 + 导出时间 + 操作人 + 版本 + AI-IEP） */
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