package io.github.aureliomo.prismlock;

import android.content.ContentProvider;
import android.net.Uri;
import android.os.Process;
import java.io.IOException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowBinder;

import static org.junit.Assert.*;

/** Guards the checks that decide which update is offered and installed, and who reads settings. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class UpdateTrustTest {
    private static final String PACKAGE = "io.github.aureliomo.prismlock";

    @Test public void verifierAcceptsOnlyNewerApkOfThisPackageAndSigner() throws Exception {
        UpdateApkVerifier.check(PACKAGE, PACKAGE, "key", "key", 150, 151);
        rejected(() -> UpdateApkVerifier.check(PACKAGE, "other.app", "key", "key", 150, 151));
        rejected(() -> UpdateApkVerifier.check(PACKAGE, PACKAGE, "key", "attacker", 150, 151));
        rejected(() -> UpdateApkVerifier.check(PACKAGE, PACKAGE, null, null, 150, 151));
        rejected(() -> UpdateApkVerifier.check(PACKAGE, PACKAGE, "key", "key", 150, 150));
        rejected(() -> UpdateApkVerifier.check(PACKAGE, PACKAGE, "key", "key", 150, 149));
    }

    @Test public void versionsCompareNumericallyAndIgnoreTagDecorations() {
        assertTrue(Versions.isNewer("1.10.0", "1.9.9"));
        assertTrue(Versions.isNewer("v1.5.1", "1.5.0"));
        assertTrue(Versions.isNewer("2", "1.9.9"));
        assertFalse(Versions.isNewer("v1.5.0", "1.5.0"));
        assertFalse(Versions.isNewer("1.6.0-beta", "1.6.0"));
        assertFalse(Versions.isNewer("1.4.9", "1.5.0"));
        assertFalse(Versions.isNewer("", "1.5.0"));
    }

    @Test public void configProviderRefusesOtherApps() throws Exception {
        ContentProvider provider = Robolectric.setupContentProvider(ConfigProvider.class,
                "io.github.aureliomo.prismlock.config");
        Uri cfg = Uri.parse("content://io.github.aureliomo.prismlock.config/cfg");
        Uri file = Uri.parse("content://io.github.aureliomo.prismlock.config/file/dark");
        ShadowBinder.setCallingUid(Process.myUid() + 1);
        try {
            try { provider.query(cfg, null, null, null, null); fail("foreign query allowed"); }
            catch (SecurityException expected) { }
            try { provider.openFile(file, "r"); fail("foreign file read allowed"); }
            catch (SecurityException expected) { }
            ShadowBinder.setCallingUid(Process.SYSTEM_UID);
            assertNotNull(provider.query(cfg, null, null, null, null));
        } finally {
            ShadowBinder.reset();
        }
    }

    private interface Check { void run() throws Exception; }
    private static void rejected(Check check) throws Exception {
        try { check.run(); fail("untrusted update accepted"); }
        catch (IOException expected) { }
    }
}
