package exe.gurbaksh.moderation;

import exe.gurbaksh.moderation.util.IpUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class IpUtilTest {

    @Test
    void rejectsPrivateAndLoopbackWhenEnabled() {
        assertNull(IpUtil.usable("127.0.0.1", true));
        assertNull(IpUtil.usable("192.168.1.5", true));
        assertNull(IpUtil.usable("10.0.0.7", true));
        assertNull(IpUtil.usable("172.18.0.1", true));
        assertNull(IpUtil.usable("100.64.0.1", true));
        assertNull(IpUtil.usable("::1", true));
        assertNull(IpUtil.usable("fd00::1", true));
        assertNull(IpUtil.usable("fe80::1", true));
        assertNull(IpUtil.usable(null, true));
        assertNull(IpUtil.usable(" ", true));
    }

    @Test
    void keepsPublicAddresses() {
        assertEquals("8.8.8.8", IpUtil.usable("8.8.8.8", true));
        assertEquals("2001:4860:4860::8888", IpUtil.usable("2001:4860:4860::8888", true));
    }

    @Test
    void keepsEverythingWhenDisabled() {
        assertEquals("127.0.0.1", IpUtil.usable("127.0.0.1", false));
    }
}
