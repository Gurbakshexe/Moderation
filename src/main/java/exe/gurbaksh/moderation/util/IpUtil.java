package exe.gurbaksh.moderation.util;

import java.net.InetAddress;
import java.util.regex.Pattern;

public final class IpUtil {

    private static final Pattern IPV4 = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}");

    private IpUtil() {
    }

    /**
     * Returns the address when it can safely be used for IP bans, otherwise null.
     *
     * <p>Loopback, LAN, link-local and docker/proxy addresses are rejected when
     * {@code ignorePrivate} is set. This protects against a backend server seeing the
     * proxy's address instead of the player's, which would otherwise make an IP ban hit everyone.</p>
     */
    public static String usable(String ip, boolean ignorePrivate) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        if (!ignorePrivate) {
            return ip;
        }
        // Only parse literals - never trigger a DNS lookup.
        if (!IPV4.matcher(ip).matches() && ip.indexOf(':') < 0) {
            return ip;
        }
        try {
            InetAddress address = InetAddress.getByName(ip);
            byte[] raw = address.getAddress();
            boolean uniqueLocalV6 = raw.length == 16 && (raw[0] & 0xFE) == 0xFC;
            boolean carrierNat = raw.length == 4 && (raw[0] & 0xFF) == 100 && (raw[1] & 0xC0) == 0x40;
            if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isSiteLocalAddress()
                    || address.isLinkLocalAddress() || uniqueLocalV6 || carrierNat) {
                return null;
            }
        } catch (Exception e) {
            return ip;
        }
        return ip;
    }
}
