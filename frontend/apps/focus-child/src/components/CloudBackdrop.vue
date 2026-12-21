<script lang="ts" setup>
defineOptions({ name: 'CloudBackdrop' });

const clouds = [
  { id: 'c1', size: '120px' },
  { id: 'c2', size: '160px' },
  { id: 'c3', size: '96px' },
  { id: 'c4', size: '140px' },
  { id: 'c5', size: '88px' },
];
</script>

<template>
  <div aria-hidden="true" class="cloud-backdrop">
    <span
      v-for="cloud in clouds"
      :key="cloud.id"
      class="cloud-backdrop__cloud"
      :class="`cloud-backdrop__cloud--${cloud.id}`"
      :style="{ height: cloud.size, width: cloud.size }"
    ></span>
    <span class="cloud-backdrop__sun"></span>
    <span class="cloud-backdrop__star cloud-backdrop__star--a"></span>
    <span class="cloud-backdrop__star cloud-backdrop__star--b"></span>
    <span class="cloud-backdrop__star cloud-backdrop__star--c"></span>
  </div>
</template>

<style scoped>
.cloud-backdrop {
  position: fixed;
  inset: 0;
  z-index: 0;
  overflow: hidden;
  pointer-events: none;
  background: var(--grad-sky-dome);
}

.cloud-backdrop__cloud {
  position: absolute;
  display: block;
  background: var(--cloud);
  border-radius: var(--radius-pill);
  opacity: 0.5;
  filter: blur(2px);
  animation: cloud-float 16s var(--ease-soft) infinite alternate;
}

.cloud-backdrop__cloud::before,
.cloud-backdrop__cloud::after {
  position: absolute;
  display: block;
  content: '';
  background: var(--cloud);
  border-radius: var(--radius-pill);
}

.cloud-backdrop__cloud::before {
  top: -38%;
  left: 16%;
  width: 56%;
  height: 90%;
}

.cloud-backdrop__cloud::after {
  top: -22%;
  right: 10%;
  width: 42%;
  height: 72%;
}

.cloud-backdrop__cloud--c1 {
  top: 10%;
  left: -2%;
  width: 150px;
  height: 64px;
  animation-delay: 0s;
}

.cloud-backdrop__cloud--c2 {
  top: 22%;
  right: -4%;
  width: 210px;
  height: 78px;
  opacity: 0.42;
  animation-delay: -4s;
}

.cloud-backdrop__cloud--c3 {
  top: 58%;
  left: 6%;
  width: 120px;
  height: 48px;
  opacity: 0.32;
  animation-delay: -8s;
}

.cloud-backdrop__cloud--c4 {
  right: 12%;
  bottom: 10%;
  width: 190px;
  height: 72px;
  opacity: 0.35;
  animation-delay: -2s;
}

.cloud-backdrop__cloud--c5 {
  bottom: 20%;
  left: 42%;
  width: 100px;
  height: 40px;
  opacity: 0.28;
  animation-delay: -11s;
}

.cloud-backdrop__sun {
  position: absolute;
  top: -120px;
  right: -80px;
  width: 360px;
  height: 360px;
  background: var(--sun);
  border-radius: 50%;
  opacity: 0.75;
  filter: blur(16px);
}

.cloud-backdrop__star {
  position: absolute;
  display: block;
  width: 10px;
  height: 10px;
  background: var(--sun);
  border-radius: 50%;
  box-shadow: var(--gaze-glow);
  opacity: 0.8;
  animation: star-twinkle 4s var(--ease-soft) infinite alternate;
}

.cloud-backdrop__star--a {
  top: 16%;
  left: 22%;
}

.cloud-backdrop__star--b {
  top: 34%;
  right: 24%;
  width: 6px;
  height: 6px;
  animation-delay: -1.5s;
}

.cloud-backdrop__star--c {
  bottom: 24%;
  left: 18%;
  width: 8px;
  height: 8px;
  animation-delay: -2.5s;
}

@keyframes cloud-float {
  from {
    transform: translate3d(0, 0, 0);
  }

  to {
    transform: translate3d(18px, -12px, 0);
  }
}

@keyframes star-twinkle {
  from {
    opacity: 0.35;
    transform: scale(0.8);
  }

  to {
    opacity: 0.9;
    transform: scale(1.15);
  }
}

@media (max-width: 720px) {
  .cloud-backdrop__cloud--c2,
  .cloud-backdrop__cloud--c4 {
    opacity: 0.26;
  }

  .cloud-backdrop__sun {
    width: 260px;
    height: 260px;
  }
}
</style>
