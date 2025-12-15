// infrastructure/driven-adapters/mxml/src/main/java/co/com/bancolombia/mxml/MxmlMapper.java
package co.com.bancolombia.mxml;

import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.executionreport.ExecutionReportBody;
import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import co.com.bancolombia.mxml.dto.Bond;
import co.com.bancolombia.mxml.dto.BondPriceData;
import co.com.bancolombia.mxml.dto.Contract;
import co.com.bancolombia.mxml.dto.ContractBusinessObjectId;
import co.com.bancolombia.mxml.dto.ContractCategory;
import co.com.bancolombia.mxml.dto.ContractComponent;
import co.com.bancolombia.mxml.dto.ContractComponents;
import co.com.bancolombia.mxml.dto.ContractHeader;
import co.com.bancolombia.mxml.dto.ContractSource;
import co.com.bancolombia.mxml.dto.Contracts;
import co.com.bancolombia.mxml.dto.Events;
import co.com.bancolombia.mxml.dto.Flow;
import co.com.bancolombia.mxml.dto.InputBy;
import co.com.bancolombia.mxml.dto.MainEvent;
import co.com.bancolombia.mxml.dto.MxML;
import co.com.bancolombia.mxml.dto.Parties;
import co.com.bancolombia.mxml.dto.Party;
import co.com.bancolombia.mxml.dto.PartyReference;
import co.com.bancolombia.mxml.dto.Portfolio;
import co.com.bancolombia.mxml.dto.PortfolioReference;
import co.com.bancolombia.mxml.dto.Portfolios;
import co.com.bancolombia.mxml.dto.Price;
import co.com.bancolombia.mxml.dto.SecurityCapital;
import co.com.bancolombia.mxml.dto.SecurityHolderReference;
import co.com.bancolombia.mxml.dto.SecurityId;
import co.com.bancolombia.mxml.dto.SecurityWriterReference;
import co.com.bancolombia.mxml.dto.Settlement;
import co.com.bancolombia.mxml.dto.SettlementFlow;
import co.com.bancolombia.mxml.dto.Trade;
import co.com.bancolombia.mxml.dto.TradeAgreements;
import co.com.bancolombia.mxml.dto.TradeBody;
import co.com.bancolombia.mxml.dto.TradeBusinessObjectId;
import co.com.bancolombia.mxml.dto.TradeCategory;
import co.com.bancolombia.mxml.dto.TradeHeader;
import co.com.bancolombia.mxml.dto.TradeId;
import co.com.bancolombia.mxml.dto.TradeInputConditions;
import co.com.bancolombia.mxml.dto.TradeReference;
import co.com.bancolombia.mxml.dto.TradeView;
import co.com.bancolombia.mxml.dto.TradeViews;
import co.com.bancolombia.mxml.dto.Trades;
import co.com.bancolombia.mxml.dto.TypedString;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;


@Component
@RequiredArgsConstructor
public final class MxmlMapper {

    private static final ZoneOffset UTC = ZoneOffset.UTC;
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(UTC);
    private static final DateTimeFormatter HHMMSS = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(UTC);
    private static final String DEST_EXTERNAL = "external";
    private static final String FAMILY_IRD = "IRD";
    private static final String GROUP_REPO = "REPO";
    private static final String GROUP_BOND = "BOND";
    private static final String USAGE_TRADING = "TRADING";
    private static final String PAYMENT_COND_DVP = "dvp";
    private static final String MEF_CLASS_CONTRACT = "mxContractISINGLE";
    private static final String EMPTY_STR = "";
    private final MxmlProps props;

    // ====== Secciones extraídas ======

    // ===== Helpers  =====
    private static boolean isBlank (String s) {
        return s == null || s.isBlank();
    }

    private static String firstNonBlank (String... cands) {
        for (var c : cands) {
            if (c != null && !c.isBlank()) {
                return c;
            }
        }
        return null;
    }

    private static String nvl (String s, String d) {
        return isBlank(s) ? d : s;
    }

    private static String selectPrice (ExecutionReportBody b) {
        var px = b.lastPx() != null ? b.lastPx() : b.price();
        return px == null ? "" : px.toPlainString();
    }

    private static Party party (String id, String name) {
        var p = new Party();
        p.setId(id);
        p.setPartyName(name);
        return p;
    }

    private static String stripUnderscore (String v) {
        if (v == null) {
            return "";
        }
        if (v.startsWith("_")) {
            return v.substring(1);
        }
        return v;
    }


    private static String resolveLiqDate (LocalDate settlementDate, String tradeDate) {
        if (settlementDate != null) {
            return YYYYMMDD.format(settlementDate.atStartOfDay(UTC));
        }
        return tradeDate;
    }

    private static String resolveMefInstance (boolean isSimul, MxmlProps.Udp udp) {
        if (isSimul) {
            return udp.getReposimulClassInstancetype();
        }
        return udp.getBondsClassInstanceType();
    }

    public MxML map (MapArgs args) {
        // 1) Validaciones mínimas
        final var report = args.report();
        final var body = validateInputs(report, args.trader(), args.typology());
        final var currency = body.currency();
        if (isBlank(currency)) {
            throw new IllegalArgumentException("Currency (FIX) requerido");
        }

        // 2) Contexto
        final var context = buildContext(new BuildCtxParams(
                report, args.instrument(), args.trader(), args.typology(), args.settlementDate()
        ));

        // 3) Construcción por bloques
        final var events = buildEvents(context);
        final var contracts = buildContracts(context);
        final var trades = buildTrades(context);
        // 4) Ensamble root
        var root = new MxML();
        root.setVersion("1-1");
        root.setEvents(events);
        root.setContracts(contracts);
        root.setTrades(trades);
        return root;
    }

    private ExecutionReportBody validateInputs (ExecutionReport r, TraderInfo trader, Typology typology) {
        if (r == null || r.body() == null) {
            throw new IllegalArgumentException("ExecutionReport/Body es requerido");
        }
        if (trader == null || isBlank(trader.getMurexUser())) {
            throw new IllegalArgumentException("Trader no resuelto desde DB (ID_MUREX requerido)");
        }
        if (trader.getGroup() == null || trader.getDesk() == null) {
            throw new IllegalArgumentException("Trader sin grupo/mesa (MRX_USUARIOS)");
        }
        if (typology == null || isBlank(typology.typology())) {
            throw new IllegalArgumentException("Tipología requerida (SEN_TRS_RUEDA)");
        }
        return r.body();
    }

    private Ctx buildContext (BuildCtxParams params) {
        final var report = params.r();
        final var body = report.body();

        final var currency = body.currency();
        if (isBlank(currency)) {
            throw new IllegalArgumentException("Currency (FIX) requerido");
        }

        final var tradeId = firstNonBlank(body.clOrdID(), body.orderID(), body.execID(),
                "UNK-" + System.currentTimeMillis());

        final var tradeInstant = (report.tradeDateUtc() != null) ? report.tradeDateUtc() : Instant.now();
        final var tradeDate = YYYYMMDD.format(tradeInstant);
        final var settlementDate = resolveLiqDate(params.settlementDate(), tradeDate);
        final var simul = report.isSwap() || report.wheel().map("SIML"::equalsIgnoreCase).orElse(Boolean.FALSE);

        final var udpConfig = props.getUdp();
        final var mefInstance = resolveMefInstance(simul, udpConfig);
        final var bankId = udpConfig.getEntidadFilialDescripcion();
        final var bankEntity = udpConfig.getEntidadFilialCodigo();
        final var bankLegal = udpConfig.getEntidadFilialLegal();
        final var counterpartyId = firstNonBlank(udpConfig.getBanrepNit(), body.contraBroker());
        final var portfolioId = simul ? udpConfig.getReposimulPortfolio() : udpConfig.getBondsPortfolio();

        return new Ctx(
                report, body, params.instrument(), params.trader(), params.typology(),
                tradeId, tradeInstant, tradeDate, settlementDate,
                simul, mefInstance, bankId, bankEntity, bankLegal,
                counterpartyId, portfolioId, currency
        );
    }

    private Events buildEvents (Ctx c) {
        var inputBy = new InputBy();
        inputBy.setUserName(c.trader().getMurexUser());
        inputBy.setGroup(c.trader().getGroup());
        inputBy.setDesk(c.trader().getDesk());

        var objRef = new MainEvent.ObjectRef();
        objRef.setHref("#contract_" + c.tradeId());
        objRef.setObjectNature("contract");

        var main = new MainEvent();
        main.setAction("insertion");
        main.setObject(objRef);
        main.setInputBy(inputBy);

        var events = new Events();
        events.setMainEvent(main);
        return events;
    }

    // Orquestador (corto)
    private Contracts buildContracts (Ctx c) {
        var category = buildContractCategory(c);
        var header = buildContractHeader(category, props.getUdp().getSourceModule());
        var bo = buildContractBusinessObjectId(header, c.mefInstance());

        var comp = buildContractComponent(c);
        var comps = new ContractComponents();
        comps.setContractComponent(List.of(comp));

        var contract = buildContract(c, bo, comps);

        var contracts = new Contracts();
        contracts.setContract(List.of(contract));
        return contracts;
    }

    private ContractCategory buildContractCategory (Ctx c) {
        var cat = new ContractCategory();
        cat.setTypology(new TypedString(c.typology().typology()));
        cat.setUsage(new TypedString(EMPTY_STR));
        return cat;
    }

// Helpers

    private ContractHeader buildContractHeader (ContractCategory category, String sourceModule) {
        var src = new ContractSource();
        src.setSourceModule(new TypedString(sourceModule));

        var header = new ContractHeader();
        header.setContractCategory(category);
        header.setContractSource(src);
        header.setContractAgreements(EMPTY_STR);
        return header;
    }

    private ContractBusinessObjectId buildContractBusinessObjectId (ContractHeader header, String mefInstance) {
        var bo = new ContractBusinessObjectId();
        bo.setMefClass(MEF_CLASS_CONTRACT);
        bo.setMefClassInstanceType(mefInstance);
        bo.setContractHeader(header);
        return bo;
    }

    private ContractComponent buildContractComponent (Ctx c) {
        var ref = new TradeReference();
        ref.setHref("#trade_" + c.tradeId());

        var comp = new ContractComponent();
        if (c.isSimul()) {
            comp.setTypologyId(0); // SIML
        }
        comp.setTradeReference(ref);
        return comp;
    }

    private Contract buildContract (Ctx c, ContractBusinessObjectId bo, ContractComponents comps) {
        var contract = new Contract();
        contract.setId("contract_" + c.tradeId());
        contract.setMefClass(MEF_CLASS_CONTRACT);
        contract.setMefClassInstanceType(c.mefInstance());
        contract.setBusinessObjectId(bo);
        contract.setContractComponents(comps);
        return contract;
    }

    private Trades buildTrades (Ctx c) {
        var parties = buildParties(c);
        var portfolios = buildPortfolios();
        var tHeader = buildTradeHeader(c);
        var tBody = buildTradeBody(c);
        var tic = buildTradeInputConditions(c);

        var tradeBusinnessObj = new TradeBusinessObjectId();
        tradeBusinnessObj.setMefClass("mxContractITRADE");
        tradeBusinnessObj.setMefClassInstanceType(c.mefInstance());

        var trade = new Trade();
        trade.setId("trade_" + c.tradeId());
        trade.setMefClass("mxContractITRADE");
        trade.setMefClassInstanceType(c.mefInstance());
        trade.setParties(parties);
        trade.setPortfolios(portfolios);
        trade.setTradeHeader(tHeader);
        trade.setTradeBody(tBody);
        trade.setTradeInputConditions(tic);
        trade.setBusinessObjectId(tradeBusinnessObj);

        var trades = new Trades();
        trades.setTrade(List.of(trade));
        return trades;
    }

    private Parties buildParties (Ctx c) {
        final var rawCpty = nvl(c.b().contraBroker(), "");
        final var cpty = firstNonBlank(props.getUdp().getBanrepNit(), rawCpty);
        var parties = new Parties();
        parties.setParty(List.of(
                party(c.bankId(), c.bankId()),
                party(cpty, stripUnderscore(cpty))
        ));
        return parties;
    }

    private Portfolios buildPortfolios () {
        var pf = new Portfolio();
        pf.setId(null);
        pf.setPortfolioLabel("");
        var portfolios = new Portfolios();
        portfolios.setPortfolio(List.of(pf));
        return portfolios;
    }

    // ---- Orquestador
    private TradeHeader buildTradeHeader (Ctx context) {
        var tradeCategory = buildTradeCategory(context);
        var tradeId = buildTradeId(context);

        var bankTradeView = buildBankTradeView(context, tradeId);
        var counterpartyTradeView = buildCounterpartyTradeView(context);

        var tradeViews = buildTradeViews(bankTradeView, counterpartyTradeView);
        var tradeAgreements = buildTradeAgreements();

        var tradeHeader = new TradeHeader();
        tradeHeader.setTradeDate(context.tradeDate());
        tradeHeader.setTradeCategory(tradeCategory);
        tradeHeader.setTradeViews(tradeViews);
        tradeHeader.setTradeAgreements(tradeAgreements);
        return tradeHeader;
    }

    private TradeCategory buildTradeCategory (Ctx context) {
        var tradeCategory = new TradeCategory();
        tradeCategory.setTradeDestination(DEST_EXTERNAL);
        tradeCategory.setTradeFamily(FAMILY_IRD);
        tradeCategory.setTradeGroup(context.isSimul() ? GROUP_REPO : GROUP_BOND);
        tradeCategory.setTypology(context.typology().typology());
        tradeCategory.setUsage(USAGE_TRADING);
        return tradeCategory;
    }

// ---- Helpers específicos (pequeños y testeables)

    private TradeId buildTradeId (Ctx context) {
        var tradeId = new TradeId();
        tradeId.setTradeGlobalId(context.tradeId());
        return tradeId;
    }

    private TradeView buildBankTradeView (Ctx context, TradeId tradeId) {
        var bankPartyRef = new PartyReference();
        bankPartyRef.setHref("#" + context.bankId());
        bankPartyRef.setPortfolioReference(new PortfolioReference());

        var bankTradeView = new TradeView();
        bankTradeView.setPartyReference(bankPartyRef);
        bankTradeView.setUserName(context.trader().getMurexUser());
        bankTradeView.setEntity(context.bankEntity());
        bankTradeView.setTradeId(tradeId);
        return bankTradeView;
    }

    private TradeView buildCounterpartyTradeView (Ctx context) {
        var counterpartyRef = new PartyReference();
        counterpartyRef.setHref("#" + context.counterpartyId());

        var counterpartyTradeView = new TradeView();
        counterpartyTradeView.setPartyReference(counterpartyRef);
        return counterpartyTradeView;
    }

    private TradeViews buildTradeViews (TradeView bankTradeView, TradeView counterpartyTradeView) {
        var tradeViews = new TradeViews();
        tradeViews.setTradeView(List.of(bankTradeView, counterpartyTradeView));
        return tradeViews;
    }

    private TradeAgreements buildTradeAgreements () {
        var tradeAgreements = new TradeAgreements();
        tradeAgreements.setPaymentNetting(Boolean.TRUE);
        return tradeAgreements;
    }

    // ---- Orquestador (corto y legible)
    private TradeBody buildTradeBody (Ctx context) {
        var settlement = buildSettlement(context);
        var bond = buildBond(context, settlement);

        var tradeBody = new TradeBody();
        tradeBody.setBond(bond);
        return tradeBody;
    }

    private Settlement buildSettlement (Ctx context) {
        var settlementFlowDateCurrency = new Flow(context.liqDate(), context.ccy());

        var bondPriceData = new BondPriceData(selectPrice(context.b()));

        var price = new Price();
        price.setBondPriceData(bondPriceData);

        var settlementFlow = new SettlementFlow();
        settlementFlow.setFlow(settlementFlowDateCurrency);
        settlementFlow.setPrice(price);
        settlementFlow.setPaymentConditions(PAYMENT_COND_DVP);

        var settlement = new Settlement();
        settlement.setSettlementFlow(settlementFlow);
        return settlement;
    }

    private SecurityHolderReference buildHolder (Ctx context) {
        var holderReference = new SecurityHolderReference();
        holderReference.setHref("#" + context.bankId());
        holderReference.setPortfolioReference(new PortfolioReference());
        return holderReference;
    }

// ---- Helpers específicos

    private SecurityWriterReference buildWriter (Ctx c) {
        var writer = new SecurityWriterReference();
        writer.setHref("#" + c.counterpartyId());
        if (c.b().orderQty() != null) {
            writer.setSecurityCapital(new SecurityCapital(c.b().orderQty()));
        }
        return writer;
    }

    private SecurityId buildSecurityId (Ctx c) {
        var securityId = new SecurityId();

        // Evita ternarios anidados: variables intermedias claras
        var securityMarket = (c.instrument() != null) ? c.instrument().securityMarket() : null;
        securityId.setSecurityMarket(securityMarket);

        var nemo = (c.instrument() != null) ? c.instrument().nemoSen() : null;
        var display = firstNonBlank(nemo, c.b().securityID(), "");
        securityId.setSecurityDisplayLabel(display);

        return securityId;
    }

    private Bond buildBond (Ctx c, Settlement settlement) {
        var bond = new Bond();
        bond.setSecurityId(buildSecurityId(c));
        bond.setSecurityHolderReference(buildHolder(c));
        bond.setSecurityWriterReference(buildWriter(c));
        bond.setSettlement(settlement);
        bond.setValueDate(c.liqDate());
        return bond;
    }

    private TradeInputConditions buildTradeInputConditions (Ctx c) {
        var tradeInputC = new TradeInputConditions();
        var inputBy = new InputBy();
        inputBy.setUserName(c.trader().getMurexUser());
        tradeInputC.setInputBy(inputBy);
        tradeInputC.setSystemDate(c.tradeDate());
        tradeInputC.setComputerTime(HHMMSS.format(c.tradeInstant()));
        return tradeInputC;
    }

    public record MapArgs(
            ExecutionReport report,
            Instrument instrument,
            TraderInfo trader,
            Typology typology,
            LocalDate settlementDate
    ) {
    }

    private record BuildCtxParams(
            ExecutionReport r,
            Instrument instrument,
            TraderInfo trader,
            Typology typology,
            LocalDate settlementDate
    ) {
    }

    // ===== Nuevo: Contexto derivado (reduce condicionales más abajo) =====
    private record Ctx(
            ExecutionReport r,
            ExecutionReportBody b,
            Instrument instrument,
            TraderInfo trader,
            Typology typology,
            String tradeId,
            Instant tradeInstant,
            String tradeDate,     // yyyyMMdd
            String liqDate,       // yyyyMMdd
            boolean isSimul,
            String mefInstance,
            String bankId, String bankEntity, String bankLegal,
            String counterpartyId,
            String portfolioId,
            String ccy
    ) {
    }
}