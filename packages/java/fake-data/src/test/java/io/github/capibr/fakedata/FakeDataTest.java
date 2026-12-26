package io.github.capibr.fakedata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.capibr.cep.Cep;
import io.github.capibr.cnh.Cnh;
import io.github.capibr.cnpj.Cnpj;
import io.github.capibr.cns.Cns;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationException;
import io.github.capibr.cpf.Cpf;
import io.github.capibr.ddd.Ddd;
import io.github.capibr.ie.Ie;
import io.github.capibr.licenseplate.LicensePlate;
import io.github.capibr.paymentcard.CardBrand;
import io.github.capibr.paymentcard.PaymentCard;
import io.github.capibr.phone.Phone;
import io.github.capibr.pis.Pis;
import io.github.capibr.pix.Pix;
import io.github.capibr.renavam.Renavam;
import io.github.capibr.rg.Rg;
import io.github.capibr.tituloeleitor.TituloEleitor;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class FakeDataTest {
    private static final String REFERENCE = "2026-12-23";

    @AfterEach
    void restoreSource() {
        RandomSource.useSource(null);
    }

    private static PersonOptions person(long seed) {
        return PersonOptions.defaults().withSeed(seed).withReferenceDate(REFERENCE);
    }

    private static void assertMessage(String message, Runnable call) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, call::run).getMessage());
    }

    /**
     * Os primeiros sorteios respondem {@code first} (uma entrada cada, -1 para um sorteio novo), e
     * também todo sorteio no intervalo {@code range} com {@code inRange}; os outros são sorteios
     * novos com semente, para que os geradores que sorteiam de novo um número de dígitos repetidos
     * ainda terminem.
     */
    private static void draws(int[] first, int[] range, int inRange) {
        java.util.Random random = new java.util.Random(1);
        int[] count = {0};
        RandomSource.useSource((min, max) -> {
            int index = count[0]++;
            if (index < first.length && first[index] >= 0) {
                return first[index];
            }
            if (range != null && min == range[0] && max == range[1]) {
                return inRange;
            }
            return min + random.nextInt(max - min + 1);
        });
    }

    @Test
    void everyDocumentOfAPersonIsValidAndOfItsState() {
        for (int seed = 0; seed < 60; seed++) {
            Person p = FakeData.person(person(seed).withFormatted(seed % 2 == 0));
            assertTrue(Cpf.isValid(p.cpf()), p.cpf());
            assertTrue(Rg.isValid(p.rg()));
            assertTrue(Cnh.isValid(p.cnh()));
            assertTrue(TituloEleitor.isValid(p.tituloEleitor()));
            assertEquals(Tables.TITULO_UF_CODES.get(p.uf()), p.tituloEleitor().substring(8, 10));
            assertTrue(Pis.isValid(p.pis()));
            assertTrue(Cns.isValid(p.cns()));
            assertTrue(Cep.isValid(p.cep()));
            assertEquals(p.uf(), Phone.validate(p.phone()).meta().uf());
            assertEquals("landline", Phone.validate(p.phone()).meta().type());
            assertEquals("mobile", Phone.validate(p.mobile()).meta().type());
            assertEquals(
                    Phone.strip(p.phone()).substring(0, 2),
                    Phone.strip(p.mobile()).substring(0, 2));
            assertTrue(
                    p.email().matches("[a-z]+\\.[a-z]+[1-9][0-9]@example\\.(com|net|org)"),
                    p.email());
            assertNull(p.pix());
            LocalDate reference = LocalDate.parse(REFERENCE);
            assertTrue(p.age() >= 18 && p.age() <= 80);
            assertFalse(p.birthDate().isAfter(reference.minusYears(p.age())));
            assertTrue(p.birthDate().isAfter(reference.minusYears(p.age() + 1L)));
            assertEquals(3, p.name().split(" ", -1).length);
            assertTrue(Tables.FIRST_NAMES.get(p.sex()).contains(p.name().split(" ", -1)[0]));
            assertNotEquals(p.name().split(" ", -1)[1], p.name().split(" ", -1)[2]);
        }
    }

    @Test
    void everyDocumentOfACompanyIsValidAndOfItsState() {
        for (int seed = 0; seed < 40; seed++) {
            Company e =
                    FakeData.company(
                            CompanyOptions.defaults()
                                    .withSeed(seed)
                                    .withReferenceDate(REFERENCE)
                                    .withAlphanumeric(seed % 2 == 0));
            assertTrue(Cnpj.isValid(e.cnpj()), e.cnpj());
            assertEquals(seed % 2 == 0, Cnpj.validate(e.cnpj()).meta().isAlphanumeric());
            assertTrue(Ie.isValid(e.ie(), e.uf()));
            assertTrue(Cep.isValid(e.cep()));
            assertEquals(e.uf(), Phone.validate(e.phone()).meta().uf());
            assertTrue(e.email().matches("contato@[a-z-]+\\.example\\.com"), e.email());
            long days = LocalDate.parse(REFERENCE).toEpochDay() - e.openingDate().toEpochDay();
            assertTrue(days >= 30 && days <= 14_600, "days " + days);
            assertTrue(
                    e.legalName()
                            .startsWith(
                                    e.tradeName().substring(e.tradeName().lastIndexOf(' ') + 1)));
        }
    }

    @Test
    void vehiclesAndCards() {
        for (int seed = 0; seed < 40; seed++) {
            Vehicle v =
                    FakeData.vehicle(
                            VehicleOptions.defaults()
                                    .withSeed(seed)
                                    .withReferenceDate(REFERENCE)
                                    .withOldPlate(seed % 2 == 0)
                                    .withFormatted(true));
            assertTrue(LicensePlate.isValid(v.licensePlate()));
            assertEquals(
                    seed % 2 == 0 ? "old" : "mercosul",
                    LicensePlate.validate(v.licensePlate()).meta().pattern());
            assertTrue(Renavam.isValid(v.renavam()));
            assertTrue(v.modelYear() >= 2006 && v.modelYear() <= 2027);
            TestPaymentCard c =
                    FakeData.paymentCard(
                            PaymentCardOptions.defaults()
                                    .withSeed(seed)
                                    .withReferenceDate(REFERENCE)
                                    .withBrand(List.of(CardBrand.values()).get(seed % 5)));
            assertEquals(c.brand().code(), PaymentCard.validate(c.number()).meta().brand());
            assertTrue(c.expiry().matches("(0[1-9]|1[0-2])/(2[7-9]|3[0-4])"), c.expiry());
        }
        assertEquals(CardBrand.VISA, FakeData.paymentCard().brand());
        assertEquals(
                CardBrand.VISA,
                FakeData.paymentCard(PaymentCardOptions.defaults().withBrand(null)).brand());
    }

    @Test
    void drawsWithoutASeedAndCountsFromToday() {
        Set<String> cpfs = new HashSet<>();
        int year = LocalDate.now(ZoneOffset.UTC).getYear();
        for (int i = 0; i < 20; i++) {
            Person p = FakeData.person();
            cpfs.add(p.cpf());
            assertTrue(p.birthDate().getYear() <= year - 18);
            assertTrue(Cnpj.isValid(FakeData.company().cnpj()));
            Vehicle v = FakeData.vehicle();
            assertTrue(v.modelYear() >= year - 20 && v.modelYear() <= year + 1);
            assertTrue(PaymentCard.isValid(FakeData.paymentCard().number()));
        }
        assertTrue(cpfs.size() > 1);
    }

    @Test
    void theSameSeedGivesTheSameData() {
        assertEquals(FakeData.person(person(7)), FakeData.person(person(7)));
        assertNotEquals(FakeData.person(person(7)), FakeData.person(person(8)));
        assertEquals(
                FakeData.person(person(7)),
                FakeData.person(person(7).withReferenceDate(LocalDate.of(2026, 12, 23))));
        assertEquals(
                FakeData.person(
                        PersonOptions.defaults()
                                .withSeed(Long.valueOf(3))
                                .withReferenceDate(REFERENCE)),
                FakeData.person(person(3)));
        assertEquals(
                FakeData.withSeed(5, () -> FakeData.person(person(9).withSeed(null))),
                FakeData.withSeed(
                        5,
                        () ->
                                FakeData.person(
                                        PersonOptions.defaults().withReferenceDate(REFERENCE))));
    }

    @Test
    void withSeedRestoresTheSourceEvenWhenTheActionThrows() {
        RandomSource.useSource((min, max) -> min);
        assertThrows(
                IllegalStateException.class,
                () ->
                        FakeData.withSeed(
                                1,
                                () -> {
                                    throw new IllegalStateException();
                                }));
        assertEquals(0, RandomSource.randomInt(0, 9));
        assertEquals("x", FakeData.withSeed(1, () -> "x"));
        assertEquals(0, RandomSource.randomInt(0, 9));
    }

    @Test
    void checksTheSeed() {
        assertEquals(Seed.MAX_SEED, Seed.check(Seed.MAX_SEED));
        assertEquals(-Seed.MAX_SEED, Seed.check(-Seed.MAX_SEED));
        assertMessage(
                "fake-data: the seed must be an integer from -9007199254740991 to 9007199254740991",
                () -> Seed.check(Seed.MAX_SEED + 1));
        assertMessage(
                "fake-data: the seed must be an integer from -9007199254740991 to 9007199254740991",
                () -> Seed.check(-Seed.MAX_SEED - 1));
        assertThrows(
                IllegalArgumentException.class, () -> FakeData.withSeed(Long.MAX_VALUE, () -> 1));
        assertEquals(4_294_967_296.0, Seed.TWO_TO_THE_32);
    }

    @Test
    void theSequenceTurnsIntoUnitIntervalDraws() {
        LongSupplier next = Seed.sequence(0);
        assertEquals(1144304738L, next.getAsLong());
        assertEquals(1416247L, next.getAsLong());
        LongSupplier negative = Seed.sequence(-1);
        assertEquals(3850105811L, negative.getAsLong());
        // O primeiro sorteio da semente 0 é 1144304738 / 2^32 = 0,2664...
        assertEquals(2, FakeData.withSeed(0, () -> RandomSource.randomInt(0, 9)));
        assertEquals(8, FakeData.withSeed(-1, () -> RandomSource.randomInt(0, 9)));
    }

    @Test
    void readsTheState() {
        assertEquals("SP", FakeData.person(person(1).withUf("sp")).uf());
        assertEquals("AC", FakeData.person(person(1).withUf("ac")).uf());
        assertEquals(
                "TO", FakeData.company(CompanyOptions.defaults().withSeed(1L).withUf("tO")).uf());
        assertEquals("SP", FakeData.person(person(1).withUf("\t sp\0")).uf());
        for (String uf : List.of("XX", "S P", "\fSP", "\u00a0SP", "S", "", "\u017fp", "z")) {
            ValidationException e =
                    assertThrows(
                            ValidationException.class,
                            () -> FakeData.person(person(1).withUf(uf)),
                            uf);
            assertEquals(ReasonCode.UNKNOWN_UF, e.reason());
            assertEquals("fake-data", e.document());
        }
        assertEquals(
                "XX",
                assertThrows(
                                ValidationException.class,
                                () -> FakeData.company(CompanyOptions.defaults().withUf("xx")))
                        .normalized());
        // As pontas de 'a' a 'z' também sobem para maiúscula na mensagem.
        assertEquals(
                "AZ ",
                assertThrows(
                                ValidationException.class,
                                () -> FakeData.company(CompanyOptions.defaults().withUf("az ")))
                        .normalized());
    }

    @Test
    void drawsTheCepInsideEveryRangeOfTheState() {
        for (String uf : List.of("AM", "DF", "GO", "SP")) {
            Set<Integer> ranges = new HashSet<>();
            for (int seed = 0; seed < 200; seed++) {
                String cep = FakeData.person(person(seed).withUf(uf)).cep();
                int prefix = Integer.parseInt(cep.substring(0, 5));
                List<int[]> all = Tables.CEP_RANGES.get(uf);
                boolean inside = false;
                for (int i = 0; i < all.size(); i++) {
                    if (prefix >= all.get(i)[0] && prefix <= all.get(i)[1]) {
                        inside = true;
                        ranges.add(i);
                    }
                }
                assertTrue(inside, uf + " " + cep);
            }
            assertEquals(Tables.CEP_RANGES.get(uf).size(), ranges.size(), uf);
        }
        // SP começa em 01000: o prefixo mantém o seu zero.
        assertTrue(FakeData.person(person(1).withUf("SP")).cep().startsWith("0"));
        assertTrue(
                FakeData.person(person(1).withUf("SP").withFormatted(true))
                        .cep()
                        .matches("[0-9]{5}-[0-9]{3}"));
    }

    @Test
    void drawsTheEdgesOfTheCepRanges() {
        PersonOptions am = PersonOptions.defaults().withUf("AM").withReferenceDate(REFERENCE);
        draws(new int[0], new int[] {0, 799}, 0);
        assertTrue(FakeData.person(am).cep().startsWith("69000"));
        draws(new int[0], new int[] {0, 799}, 299);
        assertTrue(FakeData.person(am).cep().startsWith("69299"));
        draws(new int[0], new int[] {0, 799}, 300);
        assertTrue(FakeData.person(am).cep().startsWith("69400"));
        draws(new int[0], new int[] {0, 799}, 799);
        assertTrue(FakeData.person(am).cep().startsWith("69899"));
        PersonOptions ac = PersonOptions.defaults().withUf("AC").withReferenceDate(REFERENCE);
        draws(new int[0], new int[] {0, 99}, 99);
        assertTrue(FakeData.person(ac).cep().startsWith("69999"));
    }

    @Test
    void addsAPixKeyBuiltFromThePersonsData() {
        Person cpf = FakeData.person(person(11).withPix(PersonPixType.CPF).withFormatted(true));
        assertEquals(new PixKey(PersonPixType.CPF, Cpf.strip(cpf.cpf())), cpf.pix());
        Person email = FakeData.person(person(11).withPix(PersonPixType.EMAIL));
        assertEquals(email.email(), email.pix().key());
        Person phone = FakeData.person(person(11).withPix(PersonPixType.PHONE).withFormatted(true));
        assertEquals("+55" + Phone.strip(phone.mobile()), phone.pix().key());
        assertEquals("phone", Pix.validate(phone.pix().key()).meta().keyType());
        Person evp = FakeData.person(person(11).withPix(PersonPixType.EVP));
        assertEquals("evp", Pix.validate(evp.pix().key()).meta().keyType());
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", "evp");
        map.put("key", evp.pix().key());
        assertEquals(map, evp.pix().toMap());
        assertEquals(map, evp.toMap().get("pix"));
        assertThrows(UnsupportedOperationException.class, () -> evp.pix().toMap().put("x", 1));
    }

    @Test
    void checksTheAges() {
        assertEquals(18, FakeData.person(person(1).withMinAge(18).withMaxAge(18)).age());
        assertEquals(100, FakeData.person(person(1).withMinAge(100).withMaxAge(100)).age());
        assertEquals(40, FakeData.person(person(1).withMinAge(40).withMaxAge(40)).age());
        assertMessage(
                "fake-data: ages must be integers from 18 to 100, got 17",
                () -> FakeData.person(person(1).withMinAge(17)));
        assertMessage(
                "fake-data: ages must be integers from 18 to 100, got 101",
                () -> FakeData.person(person(1).withMaxAge(101)));
        assertMessage(
                "fake-data: minAge (50) is above maxAge (40)",
                () -> FakeData.person(person(1).withMinAge(50).withMaxAge(40)));
    }

    @Test
    void birthDatesOfALeapDayReference() {
        PersonOptions leap =
                PersonOptions.defaults()
                        .withUf("SP")
                        .withSex(Sex.F)
                        .withMinAge(19)
                        .withMaxAge(19)
                        .withReferenceDate("2024-02-29");
        draws(new int[] {-1, -1, -1, -1, 0}, null, 0);
        assertEquals(LocalDate.of(2004, 3, 1), FakeData.person(leap).birthDate());
        draws(new int[] {-1, -1, -1, -1, 364}, null, 0);
        Person last = FakeData.person(leap);
        assertEquals(LocalDate.of(2005, 2, 28), last.birthDate());
        assertEquals(19, last.age());
    }

    @Test
    void checksTheReferenceDate() {
        for (String date :
                List.of(
                        "2026-02-30",
                        "2025-02-29",
                        "1899-12-31",
                        "2026-1-01",
                        "26-01-01",
                        "2026-01-01T00:00",
                        "",
                        "2026-13-01",
                        "2026-00-10",
                        "2026-01-00",
                        "+2026-01-01",
                        "2026/01/01",
                        "hoje",
                        "2026-01-32",
                        "2026-04-31")) {
            assertMessage(
                    "fake-data: the reference date must be a YYYY-MM-DD date from 1900 on, got \""
                            + date
                            + "\"",
                    () -> FakeData.vehicle(VehicleOptions.defaults().withReferenceDate(date)));
        }
        int modelYear =
                FakeData.vehicle(
                                VehicleOptions.defaults()
                                        .withSeed(1L)
                                        .withReferenceDate("1900-01-01"))
                        .modelYear();
        assertTrue(modelYear >= 1880 && modelYear <= 1901, "model year " + modelYear);
        assertEquals(LocalDate.of(2024, 2, 29), LocalDate.parse("2024-02-29"));
        assertTrue(
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2024-02-29"))
                        .expiry()
                        .matches("[0-9]{2}/[0-9]{2}"));
        assertTrue(
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2026-12-31"))
                        .expiry()
                        .matches("[0-9]{2}/(2[7-9]|3[0-4])"));
        assertTrue(
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2026-01-01"))
                        .expiry()
                        .matches("[0-9]{2}/(2[7-9]|3[0-4])"));
        assertMessage(
                "fake-data: the reference date must be a YYYY-MM-DD date from 1900 on, got \"+10000-01-01\"",
                () ->
                        FakeData.paymentCard(
                                PaymentCardOptions.defaults()
                                        .withReferenceDate(LocalDate.of(10000, 1, 1))));
    }

    @Test
    void writesTheExpiryWithTwoDigits() {
        RandomSource.useSource((min, max) -> min);
        TestPaymentCard low =
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2091-06-01"));
        assertEquals("01/92", low.expiry());
        RandomSource.useSource((min, max) -> max);
        assertEquals(
                "12/99",
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2091-06-01"))
                        .expiry());
        assertEquals(
                "12/00",
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2092-06-01"))
                        .expiry());
        assertEquals(
                "12/09",
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2101-06-01"))
                        .expiry());
        assertEquals(
                "12/10",
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2102-06-01"))
                        .expiry());
        RandomSource.useSource((min, max) -> max == 12 ? 9 : min);
        assertTrue(
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2091-06-01"))
                        .expiry()
                        .startsWith("09/"));
        RandomSource.useSource((min, max) -> max == 12 ? 10 : min);
        assertTrue(
                FakeData.paymentCard(PaymentCardOptions.defaults().withReferenceDate("2091-06-01"))
                        .expiry()
                        .startsWith("10/"));
    }

    @Test
    void foldsTheNamesForTheEmail() {
        draws(new int[] {0, 0, 0}, null, 0);
        Company e =
                FakeData.company(
                        CompanyOptions.defaults().withUf("SP").withReferenceDate(REFERENCE));
        assertEquals("Silva Comércio de Alimentos Ltda", e.legalName());
        assertEquals("Alimentos Silva", e.tradeName());
        assertEquals("contato@alimentos-silva.example.com", e.email());
        draws(new int[] {6, 14, 3}, null, 0);
        Company folded =
                FakeData.company(
                        CompanyOptions.defaults().withUf("SP").withReferenceDate(REFERENCE));
        assertEquals("Autopeças " + Tables.SURNAMES.get(6), folded.tradeName());
        assertTrue(folded.email().startsWith("contato@autopecas-"), folded.email());
        assertTrue(folded.legalName().endsWith(" Ltda EPP"));
        Map<String, Object> map = e.toMap();
        assertEquals(
                List.of(
                        "legalName",
                        "tradeName",
                        "cnpj",
                        "ie",
                        "uf",
                        "openingDate",
                        "cep",
                        "phone",
                        "email"),
                List.copyOf(map.keySet()));
        assertEquals(e.openingDate().toString(), map.get("openingDate"));
        assertThrows(UnsupportedOperationException.class, () -> map.put("x", 1));
        draws(new int[0], new int[] {30, 14_600}, 30);
        assertEquals(
                LocalDate.parse(REFERENCE).minusDays(30),
                FakeData.company(CompanyOptions.defaults().withReferenceDate(REFERENCE))
                        .openingDate());
        draws(new int[0], new int[] {30, 14_600}, 14_600);
        assertEquals(
                LocalDate.parse(REFERENCE).minusDays(14_600),
                FakeData.company(CompanyOptions.defaults().withReferenceDate(REFERENCE))
                        .openingDate());
    }

    @Test
    void mapsOfThePersonTheVehicleAndTheCard() {
        Person p = FakeData.person(person(1));
        Map<String, Object> map = p.toMap();
        assertEquals(
                List.of(
                        "name",
                        "sex",
                        "birthDate",
                        "age",
                        "cpf",
                        "rg",
                        "cnh",
                        "tituloEleitor",
                        "pis",
                        "cns",
                        "uf",
                        "cep",
                        "phone",
                        "mobile",
                        "email",
                        "pix"),
                List.copyOf(map.keySet()));
        assertEquals(p.sex().code(), map.get("sex"));
        assertEquals(p.age(), map.get("age"));
        assertNull(map.get("pix"));
        assertThrows(UnsupportedOperationException.class, () -> map.put("x", 1));
        Vehicle v = new Vehicle("ABC1D23", "12345678900", 2020);
        Map<String, Object> vehicle = new LinkedHashMap<>();
        vehicle.put("licensePlate", "ABC1D23");
        vehicle.put("renavam", "12345678900");
        vehicle.put("modelYear", 2020);
        assertEquals(vehicle, v.toMap());
        assertEquals(List.copyOf(vehicle.keySet()), List.copyOf(v.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> v.toMap().put("x", 1));
        TestPaymentCard c = new TestPaymentCard("4111111111111111", CardBrand.ELO, "01/30");
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("number", "4111111111111111");
        card.put("brand", "elo");
        card.put("expiry", "01/30");
        assertEquals(card, c.toMap());
        assertEquals(List.copyOf(card.keySet()), List.copyOf(c.toMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> c.toMap().put("x", 1));
    }

    @Test
    void drawsBothSexesAndEverySurnamePair() {
        Set<Sex> sexes = new HashSet<>();
        for (int seed = 0; seed < 40; seed++) {
            sexes.add(FakeData.person(person(seed)).sex());
        }
        assertEquals(2, sexes.size());
        assertEquals(Sex.F, FakeData.person(person(1).withSex(Sex.F)).sex());
        assertEquals(Sex.M, FakeData.person(person(1).withSex(Sex.M)).sex());
        // O último sobrenome pula o do meio: os sorteios são nome, sobrenome do meio, último
        // sobrenome.
        PersonOptions sp =
                PersonOptions.defaults().withUf("SP").withSex(Sex.F).withReferenceDate(REFERENCE);
        draws(new int[] {-1, 3, 3}, null, 0);
        String[] name = FakeData.person(sp).name().split(" ", -1);
        assertEquals(Tables.SURNAMES.get(3), name[1]);
        assertEquals(Tables.SURNAMES.get(4), name[2]);
        draws(new int[] {-1, 3, 2}, null, 0);
        name = FakeData.person(sp).name().split(" ", -1);
        assertEquals(Tables.SURNAMES.get(2), name[2]);
        draws(new int[] {-1, 3, 4}, null, 0);
        name = FakeData.person(sp).name().split(" ", -1);
        assertEquals(Tables.SURNAMES.get(5), name[2]);
        int top = Tables.SURNAMES.size() - 2;
        draws(new int[] {-1, top + 1, top}, null, 0);
        name = FakeData.person(sp).name().split(" ", -1);
        assertEquals(Tables.SURNAMES.get(top), name[2]);
        PersonOptions any = PersonOptions.defaults().withUf("SP").withReferenceDate(REFERENCE);
        draws(new int[] {1}, null, 0);
        assertEquals(Sex.M, FakeData.person(any).sex());
        draws(new int[] {0}, null, 0);
        assertEquals(Sex.F, FakeData.person(any).sex());
    }

    @Test
    void theAreaCodesOfAStateAreItsOwn() {
        for (String uf : Tables.UFS) {
            Person p = FakeData.person(person(1).withUf(uf));
            assertEquals(uf, Ddd.info(Phone.strip(p.phone()).substring(0, 2)).orElseThrow().uf());
        }
        // O 61 é do DF: uma pessoa de GO nunca o recebe.
        for (int seed = 0; seed < 50; seed++) {
            assertNotEquals(
                    "61",
                    Phone.strip(FakeData.person(person(seed).withUf("GO")).phone())
                            .substring(0, 2));
        }
    }

    @Test
    void options() {
        assertEquals(
                new PersonOptions(null, false, null, null, null, 18, 80, null),
                PersonOptions.defaults());
        assertEquals(
                new PersonOptions(1L, true, "2026-01-01", "SP", Sex.F, 20, 30, PersonPixType.CPF),
                PersonOptions.defaults()
                        .withSeed(1L)
                        .withFormatted(true)
                        .withReferenceDate("2026-01-01")
                        .withUf("SP")
                        .withSex(Sex.F)
                        .withMinAge(20)
                        .withMaxAge(30)
                        .withPix(PersonPixType.CPF));
        PersonOptions all =
                new PersonOptions(1L, true, "2026-01-01", "SP", Sex.F, 20, 30, PersonPixType.CPF);
        assertEquals(
                all,
                all.withSeed(1L)
                        .withFormatted(true)
                        .withReferenceDate("2026-01-01")
                        .withUf("SP")
                        .withSex(Sex.F)
                        .withMinAge(20)
                        .withMaxAge(30)
                        .withPix(PersonPixType.CPF));
        assertEquals(new CompanyOptions(null, false, null, null, false), CompanyOptions.defaults());
        CompanyOptions company = new CompanyOptions(2L, true, "2026-01-01", "RJ", true);
        assertEquals(
                company,
                CompanyOptions.defaults()
                        .withSeed(2)
                        .withFormatted(true)
                        .withReferenceDate(LocalDate.of(2026, 1, 1))
                        .withUf("RJ")
                        .withAlphanumeric(true));
        assertEquals(
                company,
                company.withSeed(2L)
                        .withFormatted(true)
                        .withReferenceDate("2026-01-01")
                        .withUf("RJ")
                        .withAlphanumeric(true));
        assertEquals(new VehicleOptions(null, false, null, false), VehicleOptions.defaults());
        VehicleOptions vehicle = new VehicleOptions(3L, true, "2026-01-01", true);
        assertEquals(
                vehicle,
                VehicleOptions.defaults()
                        .withSeed(3)
                        .withFormatted(true)
                        .withReferenceDate(LocalDate.of(2026, 1, 1))
                        .withOldPlate(true));
        assertEquals(
                vehicle,
                vehicle.withSeed(3L)
                        .withFormatted(true)
                        .withReferenceDate("2026-01-01")
                        .withOldPlate(true));
        assertEquals(
                new PaymentCardOptions(null, false, null, null), PaymentCardOptions.defaults());
        PaymentCardOptions paymentCard =
                new PaymentCardOptions(4L, true, "2026-01-01", CardBrand.AMEX);
        assertEquals(
                paymentCard,
                PaymentCardOptions.defaults()
                        .withSeed(4)
                        .withFormatted(true)
                        .withReferenceDate(LocalDate.of(2026, 1, 1))
                        .withBrand(CardBrand.AMEX));
        assertEquals(
                paymentCard,
                paymentCard
                        .withSeed(4L)
                        .withFormatted(true)
                        .withReferenceDate("2026-01-01")
                        .withBrand(CardBrand.AMEX));
        PersonOptions dated = PersonOptions.defaults().withReferenceDate(LocalDate.of(2026, 1, 1));
        assertEquals("2026-01-01", dated.referenceDate());
        assertEquals(1L, PersonOptions.defaults().withSeed(1).seed());
    }

    @Test
    void enumCodes() {
        assertEquals("F", Sex.F.code());
        assertEquals("M", Sex.M.toString());
        assertEquals("cpf", PersonPixType.CPF.code());
        assertEquals("email", PersonPixType.EMAIL.code());
        assertEquals("phone", PersonPixType.PHONE.code());
        assertEquals("evp", PersonPixType.EVP.toString());
    }
}
