/**
 * Dynamic Store Badges Configuration for Caffeine Landing Page
 * ------------------------------------------------------------
 * Add or enable marketplaces (Google Play, Indus Appstore, F-Droid, etc.) below:
 * 1. Paste the store listing URL in `url`
 * 2. Set `enabled: true`
 *
 * Optional: set `badgeImage` to an official SVG/PNG badge URL (with automatic local fallback),
 * or use built-in store `icon` keys:
 * "appgallery" | "playstore" | "github" | "indus" | "fdroid" | "galaxystore" | "apk"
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
      badgeImage:
        "https://commons.wikimedia.org/wiki/Special:FilePath/Huawei_AppGallery_Badge_Black_EN.svg",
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
