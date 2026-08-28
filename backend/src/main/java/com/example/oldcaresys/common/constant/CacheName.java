package com.example.oldcaresys.common.constant;

/** Spring Cache 缓存名称，后续套餐和活动缓存也统一在这里登记。 */
public final class CacheName {

    /** 按配置 key 缓存单个系统配置。 */
    public static final String SYS_CONFIG = "sysConfig";
    /** 缓存完整系统配置列表。 */
    public static final String SYS_CONFIG_LIST = "sysConfigList";
    /** 会员端公开活动列表。 */
    public static final String ACTIVITY_LIST = "activityList";
    /** 会员端公开活动详情。 */
    public static final String ACTIVITY_DETAIL = "activityDetail";
    /** 会员端查询不到的活动 ID，短暂缓存缺失标记以减少重复查库。 */
    public static final String ACTIVITY_MISSING = "miss:activity";
    /** 会员端启用的体检套餐列表。 */
    public static final String APPOINTMENT_PACKAGE_LIST = "appointmentPackageList";
    /** 会员端体检套餐详情。 */
    public static final String APPOINTMENT_PACKAGE_DETAIL = "appointmentPackageDetail";
    /** 会员端查询不到的套餐 ID，短暂缓存缺失标记以减少重复查库。 */
    public static final String APPOINTMENT_PACKAGE_MISSING = "miss:appointmentPackage";
    /** 管理端仪表盘核心统计，使用 30 秒独立 TTL。 */
    public static final String DASHBOARD_SUMMARY = "dashboardSummary";

    private CacheName() {
    }
}
