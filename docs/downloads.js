/**
 * Dynamic Store Badges Configuration for Caffeine Landing Page
 * ------------------------------------------------------------
 * Add or enable marketplaces (Google Play, Indus Appstore, F-Droid, etc.) below:
 * 1. Paste the store URL in `url`
 * 2. Set `enabled: true`
 *
 * Built-in store `icon` keys (full-color official-style logos):
 * "appgallery" | "playstore" | "github" | "indus" | "fdroid" | "galaxystore" | "apk"
 *
 * Optional: set `badgeImage` to an official SVG/PNG badge URL if you prefer a raw image badge.
 */
window.CAFFEINE_CONFIG = {
  version: "1.0.2",
  packageName: "com.mrsihab.caffeine",
  minAndroid: "Android 7.0+ (API 24)",
  downloads: [
    {
      id: "appgallery",
      prefix: "EXPLORE IT ON",
      name: "AppGallery",
      url: "https://appgallery.huawei.com/app/C120050281",
      icon: "appgallery",
      enabled: true,
    },
    {
      id: "github-releases",
      prefix: "DOWNLOAD ON",
      name: "GitHub Releases",
      url: "https://github.com/mrshiab/caffeine/releases",
      icon: "github",
      enabled: true,
    },
    {
      id: "playstore",
      prefix: "GET IT ON",
      name: "Google Play",
      url: "https://play.google.com/store/apps/details?id=com.mrsihab.caffeine",
      icon: "playstore",
      enabled: false,
    },
    {
      id: "indus",
      prefix: "AVAILABLE ON",
      name: "Indus Appstore",
      url: "",
      icon: "indus",
      enabled: false,
    },
    {
      id: "fdroid",
      prefix: "GET IT ON",
      name: "F-Droid",
      url: "",
      icon: "fdroid",
      enabled: false,
    },
  ],
};
