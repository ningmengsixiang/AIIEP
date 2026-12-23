package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.service.IFocusDtxSessionService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 管理端数字疗法场次（20124 / T39）。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/dtx/session")
public class FocusDtxSessionController extends BaseController {

    private final IFocusDtxSessionService sessionService;

    @SaCheckPermission("focus:dtxSession:query")
    @GetMapping("/list")
    public TableDataInfo<Map<String, Object>> list(@RequestParam(required = false) Long rxId,
                                                   @RequestParam(required = false) Long childId,
                                                   @RequestParam(required = false) Long sceneId,
                                                   @RequestParam(required = false) String endReason,
                                                   @RequestParam(required = false) String beginDate,
                                                   @RequestParam(required = false) String endDate,
                                                   PageQuery pageQuery) {
        return sessionService.page(query(rxId, childId, sceneId, endReason, beginDate, endDate), pageQuery);
    }

    @SaCheckPermission("focus:dtxSession:query")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(sessionService.detail(id));
    }

    @SaCheckPermission("focus:dtxSession:export")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(HttpServletResponse response,
                                         @RequestParam(required = false) Long rxId,
                                         @RequestParam(required = false) Long childId,
                                         @RequestParam(required = false) Long sceneId,
                                         @RequestParam(required = false) String endReason,
                                         @RequestParam(required = false) String beginDate,
                                         @RequestParam(required = false) String endDate) {
        List<Map<String, Object>> rows = sessionService.exportRows(query(rxId, childId, sceneId, endReason, beginDate, endDate));
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("场次ID,处方编号,儿童ID,儿童姓名,场景编码,场景名称,开始时间,结束时间,时长(秒),时长上限快照(秒),完成度(%),互动轮次,主动发起,平均反应时(ms),结束原因,设备模式,同步状态\n");
        for (Map<String, Object> r : rows) {
            sb.append(csv(r.get("sessionId"))).append(',').append(csv(r.get("rxNo"))).append(',').append(csv(r.get("childId"))).append(',').append(csv(r.get("childName"))).append(',')
                .append(csv(r.get("sceneCode"))).append(',').append(csv(r.get("sceneName"))).append(',').append(csv(r.get("startedAt"))).append(',')
                .append(csv(r.get("endedAt"))).append(',').append(csv(r.get("durationSec"))).append(',').append(csv(r.get("durationLimitSnapshot"))).append(',')
                .append(csv(r.get("completionRate"))).append(',').append(csv(r.get("interactionRounds"))).append(',').append(csv(r.get("initiativeCount"))).append(',')
                .append(csv(r.get("avgReactionMs"))).append(',').append(csv(r.get("endReasonLabel"))).append(',').append(csv(r.get("deviceMode"))).append(',')
                .append(csv(r.get("syncStatus"))).append('\n');
        }
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        // Sa-Token 拦截器会先把响应 Content-Type 设为 application/json，这里显式覆盖为 CSV
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dtx-sessions.csv\"");
        return ResponseEntity.ok().body(bytes);
    }

    private Map<String, Object> query(Long rxId, Long childId, Long sceneId, String endReason, String beginDate, String endDate) {
        Map<String, Object> q = new HashMap<>();
        q.put("rxId", rxId); q.put("childId", childId); q.put("sceneId", sceneId); q.put("endReason", endReason);
        q.put("beginDate", beginDate); q.put("endDate", endDate);
        return q;
    }

    private static String csv(Object v) {
        if (v == null || "null".equals(String.valueOf(v))) return "";
        String s = String.valueOf(v).replace("\"", "\"\"");
        return s.contains(",") || s.contains("\n") || s.contains("\"") ? "\"" + s + "\"" : s;
    }
}
