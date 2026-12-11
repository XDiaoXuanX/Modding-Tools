package com.moddingtools.patcher;

import android.content.Context;

/**
 * v4.27: pesan install yang tampil ke user diformat dari strings.xml di
 * batas Android, mengikuti bahasa aplikasi yang sedang aktif.
 * InstallSessionPlan/InstallConfirm tetap murni Java untuk klasifikasi
 * status/fallback dan uji host; teks tampilannya tidak lagi hardcoded.
 */
final class LocalizedInstallMessages {
    private LocalizedInstallMessages() {}

    static String formatStatus(Context ctx, int status, String message, String pkg) {
        String base;
        switch (status) {
            case InstallSessionPlan.STATUS_PENDING_USER_ACTION:
                base = ctx.getString(R.string.install_status_pending); break;
            case InstallSessionPlan.STATUS_SUCCESS:
                base = ctx.getString(R.string.install_status_success); break;
            case InstallSessionPlan.STATUS_FAILURE_ABORTED:
                base = ctx.getString(R.string.install_status_aborted); break;
            case InstallSessionPlan.STATUS_FAILURE_BLOCKED:
                base = ctx.getString(R.string.install_status_blocked); break;
            case InstallSessionPlan.STATUS_FAILURE_CONFLICT:
                base = ctx.getString(R.string.install_status_conflict); break;
            case InstallSessionPlan.STATUS_FAILURE_INCOMPATIBLE:
                base = ctx.getString(R.string.install_status_incompatible); break;
            case InstallSessionPlan.STATUS_FAILURE_INVALID:
                base = ctx.getString(R.string.install_status_invalid); break;
            case InstallSessionPlan.STATUS_FAILURE_STORAGE:
                base = ctx.getString(R.string.install_status_storage); break;
            case InstallSessionPlan.STATUS_FAILURE_TIMEOUT:
                base = ctx.getString(R.string.install_status_timeout); break;
            case InstallSessionPlan.STATUS_FAILURE:
                base = ctx.getString(R.string.install_status_failure); break;
            default:
                base = ctx.getString(R.string.install_status_unknown,
                        InstallSessionPlan.statusName(status)); break;
        }
        String p = (pkg == null || pkg.length() == 0) ? "" : " (" + pkg + ")";
        String m = (message == null || message.length() == 0) ? "" : " — " + message;
        return base + p + m;
    }

    static String fallbackMessage(Context ctx, int fallback) {
        switch (fallback) {
            case InstallConfirm.FALLBACK_VIEW:
                return ctx.getString(R.string.install_fallback_view);
            case InstallConfirm.FALLBACK_SAI:
                return ctx.getString(R.string.install_fallback_sai);
            default:
                return ctx.getString(R.string.install_fallback_none);
        }
    }
}
