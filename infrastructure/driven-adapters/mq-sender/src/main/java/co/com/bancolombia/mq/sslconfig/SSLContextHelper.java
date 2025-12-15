package co.com.bancolombia.mq.sslconfig;

import co.com.bancolombia.commons.jms.security.SSLCredentials;

import javax.net.ssl.SSLSocketFactory;

public interface SSLContextHelper {
    SSLSocketFactory buildFromPem(SSLCredentials credentials);
}
