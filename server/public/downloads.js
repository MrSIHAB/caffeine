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
  version: "1.1.0",
  packageName: "com.mrsihab.caffeine",
  minAndroid: "Android 7.0+ (API 24)",
  downloads: [
    {
      id: "appgallery",
      name: "Explore it on AppGallery",
      badgeImage: "https://github.com/MrSIHAB/badge/blob/main/appgallery/black.png?raw=true",
      url: "https://appgallery.huawei.com/app/C120050281",
      enabled: true,
    },
    {
      id: "github",
      name: "Get it on GitHub",
      badgeImage: "https://github.com/MrSIHAB/badge/blob/main/github/outlined.png?raw=true",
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
      id: "orionstore",
      name: "Get on Orion Store",
      badgeImage: "https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png",
      url: "https://rookieenough.github.io/Orion-Data/app/?id%3Dcaffeine",
      enabled: true,
    },
  ],
};
