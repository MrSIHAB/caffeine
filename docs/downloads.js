/**
 * Official Store Badge Configuration for Caffeine Landing Page
 * ------------------------------------------------------------
 * Each entry renders an official badge image (`badgeImage`) linking to (`url`).
 * To add or enable a marketplace (e.g., Google Play, Indus Appstore, F-Droid):
 * 1. Set `badgeImage` to the official badge image URL
 * 2. Set `url` to your app's store/download page
 * 3. Set `enabled: true`
 */
window.CAFFEINE_CONFIG = {
  version: "1.0.2",
  packageName: "com.mrsihab.caffeine",
  minAndroid: "Android 7.0+ (API 24)",
  downloads: [
    {
      id: "appgallery",
      name: "Explore it on AppGallery",
      badgeImage:
        "https://github.com/MrSIHAB/badge/blob/main/explore-it-on-appgallery-black.png?raw=true",
      url: "https://appgallery.huawei.com/app/C120050281",
      enabled: true,
    },
    {
      id: "github",
      name: "Get it on GitHub",
      badgeImage: "https://raw.githubusercontent.com/MrSIHAB/badge/refs/heads/main/get-it-on-github.png",
      url: "https://github.com/MrSIHAB/caffeine/releases",
      enabled: true,
    },
    {
      id: "apkpure",
      name: "Download on ApkPure",
      badgeImage: "https://github.com/MrSIHAB/badge/blob/main/apkpure/outlined.png?raw=true",
      url: "https://apkpure.com/p/com.mrsihab.caffeine",
      enabled: true,
    },
    {
      id: "playstore",
      name: "Get it on Google Play",
      badgeImage:
        "https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png",
      url: "https://play.google.com/store/apps/details?id=com.mrsihab.caffeine",
      enabled: false,
    },
    {
      id: "fdroid",
      name: "Get it on F-Droid",
      badgeImage: "https://fdroid.gitlab.io/artwork/badge/get-it-on.png",
      url: "",
      enabled: false,
    },
    {
      id: "indus",
      name: "Get it on Indus Appstore",
      badgeImage: "",
      url: "",
      enabled: false,
    },
  ],
};
