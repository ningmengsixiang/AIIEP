const TOKEN_KEY = 'focus_parent_token';
const REMEMBER_KEY = 'focus_parent_remember';

export function getToken(): string {
  return sessionStorage.getItem(TOKEN_KEY) || localStorage.getItem(TOKEN_KEY) || '';
}

export function setToken(token: string, remember = false) {
  clearToken();
  sessionStorage.setItem(TOKEN_KEY, token);
  if (remember) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(REMEMBER_KEY, '1');
  }
}

export function clearToken() {
  sessionStorage.removeItem(TOKEN_KEY);
  if (localStorage.getItem(REMEMBER_KEY) === '1' || localStorage.getItem(TOKEN_KEY)) {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REMEMBER_KEY);
  }
}

export function isRemembered(): boolean {
  return localStorage.getItem(REMEMBER_KEY) === '1';
}