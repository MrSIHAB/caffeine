/**
 * Dynamic Download & Marketplace Configuration for Caffeine Landing Page
 * --------------------------------------------------------------------
 * To add or enable a marketplace (e.g., Google Play, Indus Appstore, F-Droid):
 * 1. Find its entry below (or duplicate an object)
 * 2. Paste the store listing URL in `url`
 * 3. Set `enabled: true`
 *
 * Supported `icon` keys:
 * "appgallery" | "github" | "playstore" | "indus" | "fdroid" | "apk" | "link"
 */
window.CAFFEINE_CONFIG = {
  version: "1.0.2",
  packageName: "com.mrsihab.caffeine",
  minAndroid: "Android 7.0+ (API 24)",
  downloads: [
    {
      id: "appgallery",
      name: "Huawei AppGallery",
      kicker: "OFFICIAL STORE",
      description: "Verified store listing with automatic updates for Huawei & Android devices.",
      actionLabel: "EXPLORE ON APPGALLERY",
      badgeText: "C120050281",
      url: "https://appgallery.huawei.com/app/C120050281",
      icon: "appgallery",
      featured: true,
      enabled: true,
    },
    {
      id: "github-releases",
      name: "GitHub Releases",
      kicker: "DIRECT APK",
      description: "Download the signed release APK directly from the open-source repository.",
      actionLabel: "DOWNLOAD APK",
      badgeText: "SIGNED APK",
      url: "https://github.com/mrshiab/caffeine/releases",
      icon: "github",
      featured: false,
      enabled: true,
    },
    {
      id: "playstore",
      name: "Google Play",
      kicker: "OFFICIAL STORE",
      description: "Automatic Play Store delivery and seamless background updates.",
      actionLabel: "GET IT ON GOOGLE PLAY",
      badgeText: "PLAY STORE",
      url: "https://play.google.com/store/apps/details?id=com.mrsihab.caffeine",
      icon: "playstore",
      featured: true,
      enabled: false,
    },
    {
      id: "indus",
      name: "Indus Appstore",
      kicker: "REGIONAL STORE",
      description: "Verified Android distribution on the Indus Appstore marketplace.",
      actionLabel: "GET ON INDUS APPSTORE",
      badgeText: "INDUS",
      url: "",
      icon: "indus",
      featured: false,
      enabled: false,
    },
    {
      id: "fdroid",
      name: "F-Droid",
      kicker: "OPEN SOURCE",
      description: "Reproducible open-source Android build distributed via F-Droid.",
      actionLabel: "GET ON F-DROID",
      badgeText: "FOSS",
      url: "",
      icon: "fdroid",
      featured: false,
      enabled: false,
    },
  ],
};
