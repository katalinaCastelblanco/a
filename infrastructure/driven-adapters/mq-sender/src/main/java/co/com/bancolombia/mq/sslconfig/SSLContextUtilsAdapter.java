package co.com.bancolombia.mq.sslconfig;

import co.com.bancolombia.commons.jms.security.SSLContextUtils;
import co.com.bancolombia.commons.jms.security.SSLCredentials;
import org.springframework.stereotype.Component;

import javax.net.ssl.SSLSocketFactory;

@Component
public class SSLContextUtilsAdapter implements SSLContextHelper {
    @Override
    public SSLSocketFactory buildFromPem(SSLCredentials credentials) {
        return SSLContextUtils.buildSSLContextFromPem(credentials).getSocketFactory();
    }
}
