import { reactive } from 'vue';

import { getCaptchaApi } from '#/api';

/**
 * RuoYi 验证码状态(captchaImage 接口返回,登录提交时需要 uuid)
 * 后端关闭验证码(sys.account.captchaEnabled=false)时 enabled 为 false,登录页不渲染验证码字段
 */
export const captchaState = reactive({
  enabled: true,
  img: '',
  uuid: '',
});

/** 刷新验证码(登录页挂载、点击图片与登录失败后刷新) */
export async function refreshCaptcha() {
  try {
    const res = await getCaptchaApi();
    captchaState.enabled = res.captchaEnabled !== false;
    captchaState.img = res.img ?? '';
    captchaState.uuid = res.uuid ?? '';
  } catch {
    // 后端不可达时静默,错误由登录提交反馈
  }
}
