# 鸿蒙签名证书（DLAM）

## 文件

| 文件 | 用途 |
| --- | --- |
| `DLAM-MoYun-Weather.p12` | 签名密钥库（含私钥 + 证书），导入 DevEco / AGC 用 |
| `DLAM-MoYun-Weather.cer` | 公钥证书（PEM/DER 兼容），上传 AGC 生成发布证书用 |
| `dlam.key` | 私钥（仅本地备份，勿外传） |

## 证书信息

- 国家/地区：CN
- 省份：Jilin
- 城市：Jilin
- 组织：DLAM
- 部门：MoYun Weather
- 通用名（姓名）：DLAM
- 有效期：10 年
- 密钥库密码：`DLAM For 2026`
- 别名：`DLAM`
- 别名密码：`DLAM For 2026`
- 签名算法：SHA256withRSA（2048 位）

## 在 DevEco Studio 中配置

1. `File > Project Structure > Signing Configs`，取消 `Automatically generate signature`。
2. Store file 选择 `DLAM-MoYun-Weather.p12`，Store password 填 `DLAM For 2026`。
3. Alias 选 `DLAM`，Key password 填 `DLAM For 2026`。
4. Profile 文件（`.p7b`）需要在 AppGallery Connect 创建应用后，由 AGC 针对
   `com.moyun.weather.dlam` 自动生成并下载；本地自签证书无法替代该 Profile。
5. 若使用命令行构建，`build-profile.json5` 的 `signingConfigs` 填：
   ```json5
   {
     "name": "release",
     "type": "HarmonyOS",
     "material": {
       "storeFile": "signing/DLAM-MoYun-Weather.p12",
       "storePassword": "DLAM For 2026",
       "keyAlias": "DLAM",
       "keyPassword": "DLAM For 2026",
       "signAlg": "SHA256withRSA",
       "profile": "signing/moyun.p7b",
       "certpath": "signing/DLAM-MoYun-Weather.cer"
     }
   }
   ```

## 发布流程（需要华为开发者账号）

1. 登录 [AppGallery Connect](https://developer.huawei.com/consumer/cn/service/josp/agc/index.html)。
2. `我的应用 > 新建应用`，包名填 `com.moyun.weather.dlam`，分类选天气。
3. `证书、APP ID 和 Profile > 证书` 上传 `DLAM-MoYun-Weather.cer`，得到发布证书。
4. `Profile > 添加`，绑定上面的证书与 APP ID，下载 `.p7b`。
5. DevEco `Build > Build Hap(s)/APP(s)`，签名后再到 AGC 提交审核/发布。

> 说明：签名私钥与证书已按你给的地址（China Jilin Jilin）和姓名（DLAM）生成，
> 密码与安卓现有证书一致。华为侧正式发布证书与 Profile 必须由 AGC 针对该包名
> 签发，任何本地工具都无法代替；把 `.p12` 与 `.cer` 导入 DevEco 后，AGC 会据此
> 生成配套 `.p7b`。
