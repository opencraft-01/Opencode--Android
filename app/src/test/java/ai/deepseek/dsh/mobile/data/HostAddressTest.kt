package ai.deepseek.dsh.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HostAddressTest {
    @Test fun bareAddressGetsHttpAndDefaultPort() {
        assertEquals("http://192.168.1.5:3080/", HostAddress.normalize("192.168.1.5")!!.href)
    }

    @Test fun explicitPortIsKept() {
        assertEquals("http://192.168.1.5:4000/", HostAddress.normalize(" 192.168.1.5:4000 ")!!.href)
    }

    @Test fun httpsKeepsNoPort() {
        assertEquals("https://example.com/", HostAddress.normalize("https://example.com/path?q=1#x")!!.href)
    }

    @Test fun port80OnHttpFallsBackTo3080LikeTheOriginal() {
        assertEquals("http://10.0.0.2:3080/", HostAddress.normalize("10.0.0.2:80")!!.href)
    }

    @Test fun localhostIsAllowedWithoutDot() {
        assertEquals("http://localhost:3080/", HostAddress.normalize("localhost")!!.href)
    }

    @Test fun invalidInputs() {
        assertNull(HostAddress.normalize(""))
        assertNull(HostAddress.normalize("   "))
        assertNull(HostAddress.normalize("myserver"))
        assertNull(HostAddress.normalize("ftp://192.168.1.5"))
        assertNull(HostAddress.normalize("192.168.1.5:99999"))
    }
}
