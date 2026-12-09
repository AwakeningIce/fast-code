package com.sunff.fastcode

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

private const val TAOBAO = "com.taobao.taobao"
private const val PDD = "com.xunmeng.pinduoduo"
private const val JD = "com.jingdong.app.mall"
private const val DOUYIN = "com.ss.android.ugc.aweme"
private const val DOUYIN_LITE = "com.ss.android.ugc.aweme.lite"
private const val KUAISHOU = "com.smile.gifmaker"
private const val KUAISHOU_LITE = "com.kuaishou.nebula"
private const val DEWU = "com.shizhuang.duapp"
private const val IDLEFISH = "com.taobao.idlefish"
private const val WECHAT = "com.tencent.mm"

private const val TB_IDENTITY_TAOBAO =
    "taobao://m.taobao.com/tbopen/index.html?h5Url=https%3A%2F%2Fpages-fast.m.taobao.com%2Fwow%2Fz%2Funiapp%2F1011717%2Flast-mile-fe%2Fend-collect-platform%2Fidentity-code%3Fx-ssr%3Dtrue"
private const val TB_IDENTITY_OPEN =
    "tbopen://m.taobao.com/tbopen/index.html?h5Url=https%3A%2F%2Fpages-fast.m.taobao.com%2Fwow%2Fz%2Funiapp%2F1011717%2Flast-mile-fe%2Fend-collect-platform%2Fidentity-code%3Fx-ssr%3Dtrue"
private const val TB_AUTH_TAOBAO =
    "taobao://m.taobao.com/tbopen/index.html?h5Url=https%3A%2F%2Fmarket.m.taobao.com%2Fapp%2Fcn-yz%2Fmulti-activity%2FauthCode.html"
private const val TB_AUTH_OPEN =
    "tbopen://m.taobao.com/tbopen/index.html?h5Url=https%3A%2F%2Fmarket.m.taobao.com%2Fapp%2Fcn-yz%2Fmulti-activity%2FauthCode.html"
// 待取列表：ali.open.nav 直达 h5「待收货」页
private const val TB_OLIST_WAIT_CONFIRM =
    "https://h5.m.taobao.com/awp/mtb/olist.htm?tabCode=waitConfirm"
private const val TB_OLIST_TAOBAO =
    "taobao://m.taobao.com/tbopen/index.html?action=ali.open.nav&h5Url=https%3A%2F%2Fh5.m.taobao.com%2Fawp%2Fmtb%2Folist.htm%3FtabCode%3DwaitConfirm"
private const val TB_OLIST_OPEN =
    "tbopen://m.taobao.com/tbopen/index.html?action=ali.open.nav&h5Url=https%3A%2F%2Fh5.m.taobao.com%2Fawp%2Fmtb%2Folist.htm%3FtabCode%3DwaitConfirm"
// 最早那版淘宝取件的两条包裹链接（菜鸟驿站入口直接复用）
private const val TB_WRAP_TAOBAO =
    "taobao://m.taobao.com/tbopen/index.html?h5Url=https%3A%2F%2Fpages-fast.m.taobao.com%2Fwow%2Fz%2Funiapp%2F1100333%2Flast-mile-fe%2Fm-end-school-tab%2Fhome"
private const val TB_WRAP_OPEN =
    "tbopen://m.taobao.com/tbopen/index.html?h5Url=https%3A%2F%2Fpages-fast.m.taobao.com%2Fwow%2Fz%2Funiapp%2F1100333%2Flast-mile-fe%2Fm-end-school-tab%2Fhome"
// 校园驿站兜底入口
private const val TB_SCHOOL_TAB =
    "https://pages-fast.m.taobao.com/wow/z/uniapp/1100333/last-mile-fe/m-end-school-tab/home"

private const val PDD_CODE_FULL =
    "pinduoduo://com.xunmeng.pinduoduo/mdkd/package?tab=ID_CODE&entry_source=11&refer_page_name=login&refer_page_sn=10169"
private const val PDD_CODE_MID = "pinduoduo://com.xunmeng.pinduoduo/mdkd/package?tab=ID_CODE&entry_source=11"
private const val PDD_BASE = "pinduoduo://com.xunmeng.pinduoduo/mdkd/package"

private const val JD_ORDER_LIST =
    "openjd://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22orderlist%22%7D"
private const val JD_MY_JD =
    "openjd://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22myJd%22%7D"
private const val JD_BARE = "openjd://"
private const val JD_MOBILE = "openapp.jdmobile://"

private const val DOUYIN_ORDER = "snssdk1128://ecom_order_list"
private const val DOUYIN_WALLET = "snssdk1128://wallet"
private const val DOUYIN_LITE_ORDER = "snssdk2329://ecom_order_list"
private const val DOUYIN_LITE_WALLET = "snssdk2329://wallet"

private const val KS_WEB =
    "kwai://webview?url=https%3A%2F%2Fapp.kwaixiaodian.com%2Fpage%2Fkwaishop-trade-order-list-app%3FlayoutType%3D4%26hyId%3DkwaishopOrder"
private const val KS_MERCHANT = "kwai://merchanthome"
private const val KS_WALLET = "kwai://mywallet"
private const val KS_BARE = "kwai://"
private const val KS_LITE_WEB =
    "ksnebula://webview?url=https%3A%2F%2Fapp.kwaixiaodian.com%2Fpage%2Fkwaishop-trade-order-list-app%3FlayoutType%3D4%26hyId%3DkwaishopOrder"
private const val KS_LITE_MERCHANT = "ksnebula://merchanthome"
private const val KS_LITE_WALLET = "ksnebula://mywallet"
private const val KS_LITE_BARE = "ksnebula://"

private const val DEWU_ORDER = "dewuapp://m.dewu.com/router/order/buyer/orderList?tabId=0"

// 闲鱼唤端（阿里「APP 唤醒」标准格式，来源：少数派 81278 / 闲鱼唤端实践）
//   fleamarket://2.taobao.com/onepiece?source=auto&action=ali.open.nav&module=h5&bootImage=0
//                  &h5Url=fleamarket://home?forward_url=<目标页>
// ⚠ h5Url 的值必须是 fleamarket:// 协议串（home + forward_url），不能再塞一个 encode 过的
//   https 网址 —— 那样 App 解析不到目标页，整条链接等于无效（v2.9 就是这么写错的）。
// ⚠ 闲鱼没有公开的「订单 / 待收货」深链：h5.m.goofish.com 下 /personal/orderlist 等路径
//   全部 404（已逐个探测），官方只暴露 home / item / user/profile / post 等少数 host。
//   所以这条入口的落点是「打开闲鱼」，再由用户在「我的 · 我买到的」里看待收货。
private const val IDLEFISH_ONEPIECE =
    "fleamarket://2.taobao.com/onepiece?source=auto&action=ali.open.nav&module=h5&bootImage=0&h5Url="
private const val IDLEFISH_HOME = "fleamarket://home"
private const val IDLEFISH_BARE = "fleamarket://"
private const val WEB_IDLEFISH = "https://www.goofish.com/"

private const val WEB_TAOBAO_CODE =
    "https://pages-fast.m.taobao.com/wow/z/uniapp/1011717/last-mile-fe/end-collect-platform/identity-code?x-ssr=true"
private const val WEB_PDD =
    "https://m.pinduoduo.net/mdkd/package?entry_source=18&extra_params=from_wx_jump%3D1&p_channel=0"
private const val WEB_JD = "https://order.jd.com/center/list.action"
private const val WEB_KUAISHOU =
    "https://app.kwaixiaodian.com/page/kwaishop-trade-order-list-app?layoutType=4&hyId=kwaishopOrder"
private const val WEB_DEWU = "https://m.dewu.com/"

private const val WX_MINI_PDD = "weixin://dl/business/?appid=wx32540bd863b27570&path=pages/index/index"
private const val WX_MINI_JD = "weixin://dl/business/?appid=wx91d27dbf599dff74&path=pages/index/index"

enum class Entry(
    @StringRes val labelRes: Int,
    @StringRes val subRes: Int,
    @DrawableRes val iconRes: Int,
    val pkg: String,
    val uris: List<String>,
    val web: String,
    @StringRes val guideRes: Int,
    val litePkg: String? = null,
    val liteUris: List<String> = emptyList(),
    val miniProgram: String? = null,
) {
    TAOBAO_CODE(
        R.string.entry_taobao_code, R.string.sub_code, R.drawable.ic_taobao, TAOBAO,
        listOf(TB_IDENTITY_TAOBAO, TB_IDENTITY_OPEN, TB_AUTH_TAOBAO, TB_AUTH_OPEN),
        WEB_TAOBAO_CODE, 0,
    ),
    PDD_CODE(
        R.string.entry_pdd_code, R.string.sub_code, R.drawable.ic_pinduoduo, PDD,
        listOf(PDD_CODE_FULL, PDD_CODE_MID, PDD_BASE),
        WEB_PDD, 0, miniProgram = WX_MINI_PDD,
    ),
    JD_CODE(
        R.string.entry_jd_code, R.string.sub_jd_code, R.drawable.ic_jd, JD,
        listOf(JD_ORDER_LIST, JD_MY_JD, JD_BARE, JD_MOBILE),
        WEB_JD, R.string.guide_jd_code, miniProgram = WX_MINI_JD,
    ),
    TAOBAO_PENDING(
        R.string.entry_taobao_pending, R.string.sub_package, R.drawable.ic_taobao, TAOBAO,
        listOf(TB_OLIST_TAOBAO, TB_OLIST_OPEN, TB_OLIST_WAIT_CONFIRM, TB_SCHOOL_TAB),
        TB_OLIST_WAIT_CONFIRM, R.string.guide_taobao_pending,
    ),
    PDD_PENDING(
        R.string.entry_pdd_pending, R.string.sub_package, R.drawable.ic_pinduoduo, PDD,
        listOf(PDD_BASE),
        WEB_PDD, R.string.guide_pdd_pending, miniProgram = WX_MINI_PDD,
    ),
    JD_PENDING(
        R.string.entry_jd_pending, R.string.sub_order, R.drawable.ic_jd, JD,
        listOf(JD_ORDER_LIST, JD_MY_JD, JD_BARE, JD_MOBILE),
        WEB_JD, R.string.guide_jd_pending, miniProgram = WX_MINI_JD,
    ),
    DOUYIN_PENDING(
        R.string.entry_douyin_pending, R.string.sub_order, R.drawable.ic_douyin, DOUYIN,
        listOf(DOUYIN_ORDER, DOUYIN_WALLET),
        "", R.string.guide_douyin,
        litePkg = DOUYIN_LITE,
        liteUris = listOf(DOUYIN_LITE_ORDER, DOUYIN_LITE_WALLET),
    ),
    KUAISHOU_PENDING(
        R.string.entry_kuaishou_pending, R.string.sub_order, R.drawable.ic_kuaishou, KUAISHOU,
        listOf(KS_WEB, KS_MERCHANT, KS_WALLET, KS_BARE),
        WEB_KUAISHOU, R.string.guide_kuaishou,
        litePkg = KUAISHOU_LITE,
        liteUris = listOf(KS_LITE_WEB, KS_LITE_MERCHANT, KS_LITE_WALLET, KS_LITE_BARE),
    ),
    CAINIAO_STATION(
        R.string.entry_cainiao, R.string.sub_package, R.drawable.ic_cainiao, TAOBAO,
        listOf(TB_WRAP_TAOBAO, TB_WRAP_OPEN, TB_SCHOOL_TAB),
        TB_SCHOOL_TAB, R.string.guide_cainiao,
    ),
    DEWU_PENDING(
        R.string.entry_dewu_pending, R.string.sub_order, R.drawable.ic_dewu, DEWU,
        listOf(DEWU_ORDER),
        WEB_DEWU, R.string.guide_dewu,
    ),
    XIANYU_PENDING(
        R.string.entry_xianyu_pending, R.string.sub_order, R.drawable.ic_xianyu, IDLEFISH,
        listOf(
            IDLEFISH_ONEPIECE + IDLEFISH_HOME,
            IDLEFISH_HOME,
            IDLEFISH_BARE,
        ),
        WEB_IDLEFISH, R.string.guide_xianyu,
    ),
    ;

    companion object {
        val codes: List<Entry> = listOf(TAOBAO_CODE, PDD_CODE, JD_CODE)
        val queries: List<Entry> = listOf(
            TAOBAO_PENDING, PDD_PENDING, JD_PENDING,
            DOUYIN_PENDING, KUAISHOU_PENDING, DEWU_PENDING,
            XIANYU_PENDING, CAINIAO_STATION,
        )
    }
}

object JumpManager {

    fun jump(context: Context, entry: Entry) {
        val ctx = context.applicationContext

        var pkg = entry.pkg
        var installed = isInstalled(ctx, pkg)
        if (!installed && entry.litePkg != null && isInstalled(ctx, entry.litePkg)) {
            pkg = entry.litePkg
            installed = true
        }

        val uris = if (pkg == entry.litePkg && entry.liteUris.isNotEmpty()) entry.liteUris else entry.uris
        for (uri in uris) {
            if (tryOpen(ctx, uri, pkg)) {
                guide(ctx, entry)
                return
            }
        }

        if (installed) {
            if (entry.miniProgram != null && openMiniProgram(ctx, entry.miniProgram)) return
            if (tryOpenInstalledApp(ctx, pkg)) {
                guide(ctx, entry)
                return
            }
        } else if (entry.miniProgram != null && openMiniProgram(ctx, entry.miniProgram)) {
            return
        }

        if (entry.web.isNotEmpty()) {
            if (installed && tryOpen(ctx, entry.web, pkg)) return
            if (tryOpen(ctx, entry.web, null)) return
        }

        Toast.makeText(
            ctx,
            ctx.getString(R.string.no_app, ctx.getString(entry.labelRes)),
            Toast.LENGTH_SHORT,
        ).show()
    }

    private fun guide(context: Context, entry: Entry) {
        if (entry.guideRes == 0) return
        Toast.makeText(context, entry.guideRes, Toast.LENGTH_SHORT).show()
    }

    private fun tryOpen(context: Context, uriString: String, pkg: String?): Boolean {
        if (uriString.isEmpty()) return false
        val uri = try {
            Uri.parse(uriString)
        } catch (e: RuntimeException) {
            return false
        }
        if (!pkg.isNullOrEmpty() && start(context, buildImplicit(uri, pkg))) return true
        return start(context, buildImplicit(uri, null))
    }

    private fun buildImplicit(uri: Uri, pkg: String?): Intent {
        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (!pkg.isNullOrEmpty()) intent.setPackage(pkg)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return intent
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    private fun openMiniProgram(context: Context, uri: String): Boolean {
        if (!isInstalled(context, WECHAT)) return false
        return tryOpen(context, uri, WECHAT)
    }

    private fun tryOpenInstalledApp(context: Context, pkg: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return start(context, intent)
    }

    fun isInstalled(context: Context, pkg: String): Boolean {
        if (pkg.isEmpty()) return false
        return try {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}
