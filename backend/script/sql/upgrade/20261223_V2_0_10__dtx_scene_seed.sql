-- T38 数字疗法场景库初始 3 场景（DTX-VR-001–003，版本 v1，已上架，无障碍四项，敏感词版本 v1）
-- 幂等：按 tenant_id + scene_code + version_no 判重；为新租户补充初始场景
insert into focus_dtx_scene
(id, tenant_id, scene_code, name, version_no, scene_type, target_skills_json, carrier, age_range, duration_min,
 script_json, difficulty_json, completion_rule, assets_license_json, accessibility_json, sensitivity_version,
 status, review_record_json, template_id, is_simulated, del_flag, create_by, create_time, update_by, update_time)
select
  (2000000000000000000 + t.rn * 100 + s.n) as id,
  t.tenant_id, s.scene_code, s.name, 'v1', s.scene_type, s.target_skills_json, '1', '3-10', s.duration_min,
  s.script_json, '{"level":1,"maxLevel":4,"adaptive":true}', s.completion_rule,
  '{"license":"AI-IEP 原创课程素材，授权用于本机构数字疗法训练","commercialUse":false}',
  '{"voicePrompt":true,"iconPrompt":true,"noCountdown":true,"pauseAllowed":true}', 'v1',
  '2', concat('{"reviewerId":0,"reviewResult":"initial","reviewNote":"T38 初始场景合规审查通过","reviewTime":"', date_format(now(), '%Y-%m-%d %H:%i:%s'), '"}'),
  null, '0', '0', 1, now(), 1, now()
from (select tenant_id, row_number() over(order by id) rn from sys_tenant where del_flag = '0') t
cross join (
  select 1 n, 'DTX-VR-001' scene_code, '云朵超市' name, '1' scene_type, 15 duration_min,
    '["轮流等待","共同注意","按序排队"]' target_skills_json,
    '{"nodes":[{"id":"greet","title":"进入云朵超市","prompt":"和收银员打招呼"},{"id":"round1","title":"第 1 轮轮流","prompt":"等小云先说完再结账"},{"id":"round2","title":"第 2 轮轮流","prompt":"轮到乐乐把商品放上柜台"},{"id":"round3","title":"第 3 轮轮流","prompt":"一起说谢谢并挥手"},{"id":"finish","title":"完成","prompt":"给自己一个大大的赞"}],"dialogs":[{"intent":"greet","reply":"你好呀，{name}！欢迎来到云朵超市，我们一起轮流买东西吧。","emotionBranches":{"happy":"今天你的笑容像云朵一样亮！","anxious":"慢慢来，我会等你准备好。","angry":"我们先深呼吸一下，再继续也可以。"},"safetyFallback":"我们先休息一下，老师会来陪你。"},{"intent":"wait","reply":"轮到我啦，请你先看看我结账，好不好？","emotionBranches":{"happy":"你等得真棒！","anxious":"没关系，我数到三再轮到你好吗？","angry":"我在这里陪着你。"},"safetyFallback":"我们先暂停，找老师帮帮忙。"},{"intent":"round","reply":"太棒了，我们完成一次轮流啦，你想再来一次吗？","emotionBranches":{"happy":"我们一起击个掌！","anxious":"你愿意再试一次就很勇敢。","angry":"先喝口水，准备好了我们再继续。"},"safetyFallback":"我们先休息一下，老师马上来。"},{"intent":"done","reply":"三轮轮流都完成啦，{name}真会等待和轮流！","emotionBranches":{"happy":"我们下次再来玩！","anxious":"你完成了，真了不起。","angry":"慢慢来，你今天已经很努力了。"},"safetyFallback":"今天先到这里，我们下次继续。"}]}' script_json,
    '完成 3 轮轮流结账并回应 NPC 2 次；无倒计时、无排行、无失败惩罚' completion_rule
  union all
  select 2, 'DTX-VR-002', '小小邮差', '2', 12,
    '["听从两步指令","语言回应","任务坚持"]',
    '{"nodes":[{"id":"pick","title":"取件","prompt":"听清两步指令：先拿红色包裹，再送到小熊家"},{"id":"deliver","title":"送件","prompt":"把红色包裹送到小熊家并敲门"},{"id":"respond","title":"回应","prompt":"告诉小熊：你的包裹到啦"},{"id":"finish","title":"完成","prompt":"两次两步指令都完成"}],"dialogs":[{"intent":"start","reply":"小邮差{name}，今天有两件包裹要送，先听我说两步指令哦。","emotionBranches":{"happy":"准备好了吗？出发吧！","anxious":"我会慢慢说，你听不清可以再问我。","angry":"我们先深呼吸，准备好了再出发。"},"safetyFallback":"我们先休息一下，老师会来帮你。"},{"intent":"pick","reply":"第一步，拿红色包裹；第二步，送到小熊家。你记住了吗？","emotionBranches":{"happy":"记得真清楚！","anxious":"我再说一遍，第一拿红色包裹，第二送小熊家。","angry":"不着急，我们一步一步来。"},"safetyFallback":"我们先暂停，请老师来帮忙。"},{"intent":"deliver","reply":"小熊收到包裹啦，谢谢你！","emotionBranches":{"happy":"你送得又快又稳！","anxious":"送错也没关系，我们可以再试一次。","angry":"你已经很努力了，再试一次会更好。"},"safetyFallback":"我们先休息一下，老师马上来。"},{"intent":"retry","reply":"没关系，我们再来一次，你可以先看我的图标提示。","emotionBranches":{"happy":"再试一次会更棒！","anxious":"我会陪着你，慢慢来。","angry":"先喝口水，我们休息一下再继续。"},"safetyFallback":"我们先暂停，找老师帮帮忙。"},{"intent":"done","reply":"两次两步指令都完成啦，{name}是认真听指令的小邮差！","emotionBranches":{"happy":"给你盖一个勇敢邮差章！","anxious":"你坚持完成了，真棒。","angry":"你今天很努力，我们下次继续。"},"safetyFallback":"今天先到这里，我们下次继续。"}]}',
    '完成 2 次两步指令且错误可重试；语音 + 图标双提示'
  union all
  select 3, 'DTX-VR-003', '情绪天气站', '1', 15,
    '["情绪识别","情绪表达","自我调节"]',
    '{"nodes":[{"id":"identify","title":"天气识别","prompt":"看看表情天气：晴天、多云、小雨、打雷"},{"id":"weather","title":"匹配情绪","prompt":"选择与你心情最像的天气"},{"id":"strategy","title":"调节策略","prompt":"选择一个喜欢的调节方法：深呼吸、喝水、找老师、抱抱玩偶"},{"id":"relax","title":"放松结束","prompt":"跟着云朵一起慢慢呼吸"}],"dialogs":[{"intent":"start","reply":"{name}，欢迎来到情绪天气站，这里没有对错，选一个你最像的天气吧。","emotionBranches":{"happy":"今天心情像晴天吗？","anxious":"不管什么天气，我都会陪着你。","angry":"我们可以一起看看天空是什么颜色。"},"safetyFallback":"我们现在就停下来，请老师来陪你。"},{"intent":"identify","reply":"谢谢你告诉我，这是你的心情天气。每一种天气都可以被理解。","emotionBranches":{"happy":"晴天亮亮的，真好看。","anxious":"多云也没关系，风会慢慢把它吹走。","angry":"打雷的时候，我们可以找个安全的地方待着。"},"safetyFallback":"我们先停下来，找老师抱一抱。"},{"intent":"strategy","reply":"你选了一个很好的调节方法，我们一起来试试看。","emotionBranches":{"happy":"深呼吸会让快乐更长久。","anxious":"慢慢吸气，慢慢呼气，我陪你数。","angry":"喝口水、抱抱玩偶，身体会慢慢放松。"},"safetyFallback":"我们现在就停止，请老师来陪你。"},{"intent":"relax","reply":"四轮天气都认识啦，{name}已经学会照顾自己的心情了。我们今天先到这里。","emotionBranches":{"happy":"带着好心情去玩吧！","anxious":"你已经很勇敢了，我们下次再练。","angry":"谢谢你愿意表达，我们一起慢慢来。"},"safetyFallback":"我们现在就停止，请老师来陪你。"}]}',
    '识别 4 种表情天气并选择对应调节策略；完成 4 轮后进入放松结束动画'
) s
where not exists (
  select 1 from focus_dtx_scene x where x.tenant_id = t.tenant_id and x.scene_code = s.scene_code and x.version_no = 'v1'
);
