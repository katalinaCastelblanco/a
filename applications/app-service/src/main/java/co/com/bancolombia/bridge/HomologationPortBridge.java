package co.com.bancolombia.bridge;

import co.com.bancolombia.model.bond.MrxBond;
import co.com.bancolombia.model.bond.gateways.MrxBondGateway;
import co.com.bancolombia.model.rueda.gateways.RuedaGateway;
import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import co.com.bancolombia.model.user.MrxUser;
import co.com.bancolombia.model.user.gateways.MrxUserGateway;
import co.com.bancolombia.usecase.processexecutionreport.port.out.HomologationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class HomologationPortBridge implements HomologationPort {

    private final MrxBondGateway bondGw;
    private final MrxUserGateway userGw;
    private final RuedaGateway ruedaGw;

    private static Instrument mapInstrument(MrxBond b) {
        if (b == null) {
            return null;
        }
        return new Instrument(b.getNemoSen(), b.getSecurityMarket());
    }

    private static TraderInfo mapTrader(MrxUser u) {
        if (u == null) {
            return null;
        }
        return new TraderInfo(
                u.getIdSen(),
                u.getIdMurex(),
                u.getGrupo(),
                u.getMesa()
        );
    }

    @Override
    public Mono<Instrument> findInstrumentByNemo(String nemo) {
        return bondGw.findByNemoSen(nemo)
                .map(HomologationPortBridge::mapInstrument);
    }

    @Override
    public Mono<TraderInfo> findTraderBySenUser(String sen) {
        return userGw.findByIdSen(sen)
                .map(HomologationPortBridge::mapTrader);
    }

    @Override
    public Mono<Typology> resolveTypology(String rueda, String nemo, int wd) {
        return ruedaGw.findRule(rueda, wd, nemo)
                .map(r -> new Typology(r.getTypology(), r.getTemplate(), r.getPortfolio()));
    }
}