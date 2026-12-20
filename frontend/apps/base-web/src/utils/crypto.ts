import CryptoJS from 'crypto-js';
import JSEncrypt from 'jsencrypt';

/**
 * 后端 api-decrypt 请求解密公钥(与 application.yml 的 privateKey 配对,
 * 即 yml 中「对应前端加密公钥」注释里的值,不是 publicKey 字段——那是响应加密用的)
 */
const REQUEST_PUBLIC_KEY =
  'MFwwDQYJKoZIhvcNAQEBBQADSwAwSAJBAKoR8mX0rGKLqzcWmOzbfj64K8ZIgOdHnzkXSOVOZbFu/TJhZ7rFAN+eaGkl3C4buccQd/EjEsj9ir7ijT7h96MCAwEAAQ==';

/** 生成随机 AES 密钥(后端要求 16/24/32 位);使用 Web Crypto 安全随机源(CWE-338) */
export function generateAesKey(length = 32): string {
  const chars =
    'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
  const bytes = new Uint8Array(length);
  globalThis.crypto.getRandomValues(bytes);
  let key = '';
  for (let i = 0; i < length; i++) {
    key += chars.charAt((bytes[i] ?? 0) % chars.length);
  }
  return key;
}

/** AES/ECB/PKCS7 加密,输出 base64(对齐后端 Hutool SecureUtil.aes) */
export function encryptWithAes(data: string, aesKey: string): string {
  return CryptoJS.AES.encrypt(data, CryptoJS.enc.Utf8.parse(aesKey), {
    mode: CryptoJS.mode.ECB,
    padding: CryptoJS.pad.Pkcs7,
  }).toString();
}

/** RSA 公钥加密,输出 base64 */
export function encryptWithRsa(data: string): false | string {
  const encryptor = new JSEncrypt();
  encryptor.setPublicKey(REQUEST_PUBLIC_KEY);
  return encryptor.encrypt(data);
}

/**
 * 加密 @ApiEncrypt 接口的请求体(RuoYi-Vue-Plus 官方流程):
 * 随机 AES 密钥加密 JSON 请求体;AES 密钥先 base64 再 RSA 加密,放 encrypt-key 头。
 * 后端 DecryptRequestBodyWrapper:RSA 解头 → base64 解码得 AES 密钥 → AES 解 body。
 */
export function encryptRequestBody(data: unknown): {
  body: string;
  encryptKey: string;
} {
  const aesKey = generateAesKey();
  const aesKeyBase64 = CryptoJS.enc.Base64.stringify(
    CryptoJS.enc.Utf8.parse(aesKey),
  );
  const encryptKey = encryptWithRsa(aesKeyBase64);
  if (!encryptKey) {
    throw new Error('请求加密失败:RSA 加密异常');
  }
  return { body: encryptWithAes(JSON.stringify(data), aesKey), encryptKey };
}
