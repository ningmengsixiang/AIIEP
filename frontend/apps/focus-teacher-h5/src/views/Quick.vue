<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast } from 'vant';
import { teacherApi } from '../api';
import { queueAdd, queueAll } from '../offlineQueue';
const route = useRoute(); const router = useRouter();
const students = ref<any[]>([]); const childId = ref(route.query.childId ? String(route.query.childId) : '');
const scene = ref('数学课'); const tags = ref<string[]>([]); const note = ref('');
const scores = ref({ scoreAttention: 0, scoreEmotion: 0, scorePeer: 0, scoreTask: 0, scoreRule: 0 });
const dims = [ ['scoreAttention', '专注'], ['scoreEmotion', '情绪'], ['scorePeer', '同伴'], ['scoreTask', '任务'], ['scoreRule', '规则'] ] as const;
const saving = ref(false); const msg = ref(''); const allScored = computed(() => dims.every(([k]) => scores.value[k] >= 1 && scores.value[k] <= 5));
async function save() {
  if (!childId.value) { msg.value = '请选择学生'; return; }
  if (!allScored.value) { msg.value = '五项课堂快评均为 1–5 必填'; return; }
  msg.value = '';
  const payload = { childId: childId.value, scene: scene.value, tags: tags.value, note: note.value, ...scores.value,
    observedAt: new Date().toISOString().slice(0, 19).replace('T', ' '), mode: navigator.onLine ? 'online' : 'offline',
    syncKey: 'ui-' + Date.now() + '-' + Math.random().toString(36).slice(2, 8) };
  saving.value = true;
  try {
    const data = await teacherApi('/quick', 'POST', payload);
    msg.value = '已提交 ' + data.obsNo + '，同步镜像观察记录（只读 source=5）'; showToast('提交成功'); router.push('/queue');
  } catch (e: any) {
    if (!navigator.onLine || e.status === undefined || e.status >= 500) {
      await queueAdd({ ...payload, childName: String(route.query.childName || ''), queuedAt: new Date().toISOString() });
      msg.value = '当前离线，已写入 IndexedDB 离线队列，联网后自动同步（syncKey 幂等）'; showToast('已离线保存');
    } else { msg.value = e.message; }
  } finally { saving.value = false; }
}
onMounted(async () => { try { students.value = await teacherApi('/students'); } catch {} });
</script>
<template>
  <div>
    <div class="hero"><h1>课堂快评</h1><p>五项 1–5 必填 · syncKey 幂等 · 离线自动入队</p></div>
    <div class="card">
      <div class="title">选择学生与场景</div>
      <van-radio-group v-model="childId" data-testid="quick-child-group">
        <van-radio v-for="s in students" :key="s.childId" :name="String(s.childId)" style="margin:6px 0" :data-testid="'quick-child-' + s.childId">{{ s.childName }}（{{ s.className || '未分班' }}）</van-radio>
      </van-radio-group>
      <van-field v-model="scene" label="场景" placeholder="如 数学课 / 课间" data-testid="quick-scene" />
      <div style="margin:8px 0 4px" class="muted">行为标签</div>
      <van-checkbox-group v-model="tags" direction="horizontal">
        <van-checkbox v-for="t in ['举手','离座','专注','同伴互动','情绪波动']" :key="t" :name="t" shape="square" style="margin-right:10px">{{ t }}</van-checkbox>
      </van-checkbox-group>
    </div>
    <div class="card">
      <div class="title">五项评分（1–5 必填）</div>
      <div v-for="[key, label] in dims" :key="key" class="score-row" :data-testid="'quick-row-' + key">
        <span class="label">{{ label }}</span>
        <van-rate v-model="(scores as any)[key]" :count="5" :gutter="4" :data-testid="'quick-rate-' + key" />
      </div>
      <van-field v-model="note" type="textarea" rows="2" placeholder="课堂事实备注（可选）" data-testid="quick-note" />
      <div v-if="msg" class="muted" style="margin:8px 0" data-testid="quick-msg">{{ msg }}</div>
      <van-button type="primary" block round :loading="saving" data-testid="quick-submit" @click="save">提交课堂快评</van-button>
    </div>
  </div>
</template>
