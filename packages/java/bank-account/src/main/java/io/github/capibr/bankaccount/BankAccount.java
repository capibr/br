package io.github.capibr.bankaccount;

import io.github.capibr.bankaccount.Rules.BankRule;
import io.github.capibr.core.RandomSource;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Dígitos verificadores de agência e conta dos bancos que publicam a sua regra: Banco do Brasil
 * (001), Santander (033), Bradesco (237) e Itaú (341).
 *
 * <p>O banco escolhe a regra (veja {@link #supportedBanks()}); um banco cuja regra este pacote não
 * implementa é {@code unsupported_bank}, nunca válido. O banco é um código COMPE dado como número
 * ({@code 1}) ou como string de 1 a 3 dígitos com espaços em branco ASCII opcionais em volta
 * ({@code "001"}, {@code " 1 "}).
 */
public final class BankAccount {
    /** O que uma agência ou uma conta descarta: espaços em branco ASCII, pontos e hifens. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\t\\n\\x0B\\f\\r .-]");

    /** Espaços em branco ASCII, que um código de banco descarta. */
    private static final Pattern WHITESPACE = Pattern.compile("[\\t\\n\\x0B\\f\\r ]");

    /** Um código de banco: de 1 a 3 dígitos ASCII. */
    private static final Pattern BANK = Pattern.compile("[0-9]{1,3}");

    /** Um caractere que não é dígito ASCII. */
    private static final Pattern NON_DIGIT = Pattern.compile("[^0-9]");

    /** As letras ASCII de a a z. */
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";

    /** A maiúscula de cada letra de {@link #LOWER}. */
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private BankAccount() {}

    /**
     * Uma agência ou uma conta lida como o banco a organiza: o número (completado com zeros) e o
     * seu dígito verificador ({@code null} quando o campo não tem), ou o motivo de não poder ser
     * lida.
     */
    private record Field(String number, String dv, BankAccountReason reason) {
        static Field failure(BankAccountReason reason) {
            return new Field(null, null, reason);
        }

        String mask() {
            return dv == null ? number : number + "-" + dv;
        }
    }

    /**
     * Descarta espaços em branco ASCII, pontos e hifens e passa as letras ASCII para maiúscula
     * ({@code "1234-x"} dá {@code "1234X"}). Qualquer outro caractere é mantido, para que a
     * validação o informe como {@code invalid_format}.
     *
     * @param value a agência ou a conta como digitada; {@code null} dá {@code ""}
     * @return o valor limpo
     */
    public static String strip(String value) {
        if (value == null) {
            return "";
        }
        String kept = SEPARATORS.matcher(value).replaceAll("");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < kept.length(); i++) {
            char c = kept.charAt(i);
            int letter = LOWER.indexOf(c);
            out.append(letter >= 0 ? UPPER.charAt(letter) : c);
        }
        return out.toString();
    }

    /**
     * Valida uma agência e uma conta de um banco, dígitos verificadores incluídos. A agência é
     * conferida primeiro e depois a conta, cada uma pelo formato, pelo tamanho e depois pelo dígito
     * verificador; {@code field()} diz a qual delas o motivo se refere.
     *
     * @param bank o código COMPE, por exemplo {@code "001"}
     * @param branch a agência, com o dígito verificador quando a agência do banco tem um ({@code
     *     "1234-3"} no Banco do Brasil, {@code "1234"} no Itaú)
     * @param account a conta com o dígito verificador ({@code "12345-6"}); os zeros à esquerda
     *     podem ser omitidos
     * @return o resultado
     */
    public static BankAccountResult validate(String bank, String branch, String account) {
        String strippedBranch = strip(branch);
        String strippedAccount = strip(account);
        String code = normalizeBank(bank);
        BankRule rule = Rules.RULES.get(code);
        if (rule == null) {
            return result(
                    BankAccountReason.UNSUPPORTED_BANK,
                    BankAccountField.BANK,
                    code,
                    strippedBranch,
                    strippedAccount);
        }
        Field branchField = readBranch(rule, strippedBranch);
        if (branchField.reason() != null) {
            return result(
                    branchField.reason(),
                    BankAccountField.BRANCH,
                    code,
                    strippedBranch,
                    strippedAccount);
        }
        Field accountField = readAccount(rule, strippedAccount);
        if (accountField.reason() != null) {
            return result(
                    accountField.reason(),
                    BankAccountField.ACCOUNT,
                    code,
                    strippedBranch,
                    strippedAccount);
        }
        if (rule.branchDv() != null
                && !rule.branchDv().apply(branchField.number()).contains(branchField.dv())) {
            return result(
                    BankAccountReason.BAD_CHECK_DIGIT,
                    BankAccountField.BRANCH,
                    code,
                    strippedBranch,
                    strippedAccount);
        }
        if (!rule.accountDv()
                .apply(branchField.number(), accountField.number())
                .contains(accountField.dv())) {
            return result(
                    BankAccountReason.BAD_CHECK_DIGIT,
                    BankAccountField.ACCOUNT,
                    code,
                    strippedBranch,
                    strippedAccount);
        }
        return new BankAccountResult(true, null, null, code, strippedBranch, strippedAccount);
    }

    /**
     * Valida uma agência e uma conta de um banco dado como número.
     *
     * @param bank o código COMPE, por exemplo {@code 1}
     * @param branch a agência, com o dígito verificador quando a agência do banco tem um
     * @param account a conta com o dígito verificador
     * @return o resultado
     */
    public static BankAccountResult validate(int bank, String branch, String account) {
        return validate(Integer.toString(bank), branch, account);
    }

    /**
     * Verdadeiro quando a agência e a conta de {@code bank} são válidas, dígitos verificadores
     * incluídos.
     *
     * @param bank o código COMPE, por exemplo {@code "001"}
     * @param branch a agência
     * @param account a conta
     * @return se são válidas
     */
    public static boolean isValid(String bank, String branch, String account) {
        return validate(bank, branch, account).valid();
    }

    /**
     * Verdadeiro quando a agência e a conta de {@code bank} são válidas, dígitos verificadores
     * incluídos.
     *
     * @param bank o código COMPE, por exemplo {@code 1}
     * @param branch a agência
     * @param account a conta
     * @return se são válidas
     */
    public static boolean isValid(int bank, String branch, String account) {
        return validate(bank, branch, account).valid();
    }

    /**
     * A agência e a conta no layout do banco: o número completado com zeros até o tamanho do banco,
     * depois um hífen e o dígito verificador ({@code 1234-3} e {@code 00012345-5}). Melhor esforço,
     * não confere os dígitos: um campo que não pode ser lido, ou os dois campos de um banco não
     * suportado, são devolvidos como {@link #strip(String)} os dá.
     *
     * @param bank o código COMPE, por exemplo {@code "001"}
     * @param branch a agência
     * @param account a conta
     * @return a agência e a conta formatadas
     */
    public static BranchAndAccount format(String bank, String branch, String account) {
        String strippedBranch = strip(branch);
        String strippedAccount = strip(account);
        String code = normalizeBank(bank);
        BankRule rule = Rules.RULES.get(code);
        if (rule == null) {
            return new BranchAndAccount(strippedBranch, strippedAccount);
        }
        Field branchField = readBranch(rule, strippedBranch);
        Field accountField = readAccount(rule, strippedAccount);
        return new BranchAndAccount(
                branchField.reason() == null ? branchField.mask() : strippedBranch,
                accountField.reason() == null ? accountField.mask() : strippedAccount);
    }

    /**
     * A agência e a conta no layout do banco, para um banco dado como número.
     *
     * @param bank o código COMPE, por exemplo {@code 1}
     * @param branch a agência
     * @param account a conta
     * @return a agência e a conta formatadas
     */
    public static BranchAndAccount format(int bank, String branch, String account) {
        return format(Integer.toString(bank), branch, account);
    }

    /**
     * Gera uma agência e uma conta válidas de um banco suportado, sem máscara.
     *
     * @param bank o código COMPE, por exemplo {@code "237"}
     * @return a agência e a conta
     * @throws IllegalArgumentException quando o banco não é suportado
     */
    public static BranchAndAccount generate(String bank) {
        return generate(bank, false);
    }

    /**
     * Gera uma agência e uma conta válidas de um banco suportado dado como número, sem máscara.
     *
     * @param bank o código COMPE, por exemplo {@code 237}
     * @return a agência e a conta
     * @throws IllegalArgumentException quando o banco não é suportado
     */
    public static BranchAndAccount generate(int bank) {
        return generate(Integer.toString(bank), false);
    }

    /**
     * Gera uma agência e uma conta válidas de um banco suportado dado como número.
     *
     * @param bank o código COMPE, por exemplo {@code 237}
     * @param formatted se as devolve como {@link #format(int, String, String)} as dá
     * @return a agência e a conta
     * @throws IllegalArgumentException quando o banco não é suportado
     */
    public static BranchAndAccount generate(int bank, boolean formatted) {
        return generate(Integer.toString(bank), formatted);
    }

    /**
     * Gera uma agência e uma conta válidas de um banco suportado, para dados de teste. Um dígito
     * verificador do Bradesco que pode ser {@code 0} ou {@code P} é dado como {@code 0}. Sorteia a
     * agência e depois a conta, como as outras linguagens.
     *
     * @param bank o código COMPE, por exemplo {@code "237"}
     * @param formatted se as devolve como {@link #format(String, String, String)} as dá
     * @return a agência e a conta
     * @throws IllegalArgumentException quando o banco não é suportado
     */
    public static BranchAndAccount generate(String bank, boolean formatted) {
        String code = normalizeBank(bank);
        BankRule rule = Rules.RULES.get(code);
        if (rule == null) {
            throw new IllegalArgumentException("conta-bancaria: unsupported bank \"" + bank + "\"");
        }
        String branchNumber = RandomSource.randomDigits(4);
        String accountNumber = RandomSource.randomDigits(rule.accountLength());
        String branch =
                rule.branchDv() == null
                        ? branchNumber
                        : branchNumber + rule.branchDv().apply(branchNumber).get(0);
        String account = accountNumber + rule.accountDv().apply(branchNumber, accountNumber).get(0);
        return formatted ? format(bank, branch, account) : new BranchAndAccount(branch, account);
    }

    /**
     * Os códigos COMPE dos bancos cujos dígitos verificadores este pacote confere, em ordem
     * crescente.
     *
     * @return {@code ["001", "033", "237", "341"]}, numa lista imutável
     */
    public static List<String> supportedBanks() {
        return List.copyOf(Rules.RULES.keySet());
    }

    /**
     * Verdadeiro quando {@code bank} é um de {@link #supportedBanks()} ({@code "001"}, {@code " 341
     * "}).
     *
     * @param bank o código COMPE como string
     * @return se é suportado
     */
    public static boolean isSupported(String bank) {
        return Rules.RULES.containsKey(normalizeBank(bank));
    }

    /**
     * Verdadeiro quando {@code bank} é um de {@link #supportedBanks()} ({@code 1}, {@code 341}).
     *
     * @param bank o código COMPE como número
     * @return se é suportado
     */
    public static boolean isSupported(int bank) {
        return isSupported(Integer.toString(bank));
    }

    private static BankAccountResult result(
            BankAccountReason reason,
            BankAccountField field,
            String bank,
            String strippedBranch,
            String strippedAccount) {
        return new BankAccountResult(false, reason, field, bank, strippedBranch, strippedAccount);
    }

    /**
     * Lê um código de banco como digitado: de 1 a 3 dígitos com espaços em branco ASCII opcionais
     * em volta. Devolve o código de três dígitos completado com zeros, ou {@code null} quando o
     * valor não tem esse formato.
     */
    private static String normalizeBank(String bank) {
        if (bank == null) {
            return null;
        }
        String value = WHITESPACE.matcher(bank).replaceAll("");
        return BANK.matcher(value).matches() ? "0".repeat(3 - value.length()) + value : null;
    }

    private static Field readBranch(BankRule rule, String value) {
        return readField(value, rule.branchDv() == null ? null : dvChars(rule), 4, 4);
    }

    private static Field readAccount(BankRule rule, String value) {
        return readField(value, dvChars(rule), 1, rule.accountLength());
    }

    /** Os caracteres que um dígito verificador do banco pode ser: os dígitos e a letra do banco. */
    private static String dvChars(BankRule rule) {
        return "0123456789" + rule.letter();
    }

    /**
     * Divide uma agência ou uma conta já limpa no seu número (completado com zeros até {@code max}
     * dígitos) e no seu dígito verificador, ou dá o motivo de não poder ser lida: {@code
     * wrong_length} quando está vazia ou o número tem menos de {@code min} ou mais de {@code max}
     * dígitos, {@code invalid_format} quando o número tem um caractere que não é dígito ou o dígito
     * verificador não é um de {@code dvChars}.
     */
    private static Field readField(String value, String dvChars, int min, int max) {
        String number = value;
        String dv = null;
        if (dvChars != null) {
            // Um valor vazio não tem dígito verificador: o número vazio então é wrong_length.
            dv = value.isEmpty() ? "" : value.substring(value.length() - 1);
            if (!dvChars.contains(dv)) {
                return Field.failure(BankAccountReason.INVALID_FORMAT);
            }
            number = value.substring(0, value.length() - dv.length());
        }
        if (NON_DIGIT.matcher(number).find()) {
            return Field.failure(BankAccountReason.INVALID_FORMAT);
        }
        if (number.length() < min || number.length() > max) {
            return Field.failure(BankAccountReason.WRONG_LENGTH);
        }
        return new Field("0".repeat(max - number.length()) + number, dv, null);
    }
}
