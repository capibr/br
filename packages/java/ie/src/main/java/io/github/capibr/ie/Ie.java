package io.github.capibr.ie;

import io.github.capibr.core.AbstractValidatableDocument;
import io.github.capibr.core.DocumentMeta;
import io.github.capibr.core.RandomSource;
import io.github.capibr.core.ReasonCode;
import io.github.capibr.core.ValidationResult;
import java.util.Optional;

/**
 * Validates Brazilian IE (Inscrição Estadual) numbers, with the rule of each of the 27 states.
 *
 * <p>The state picks the rule: the number of digits, the fixed leading digits some states require,
 * and the check digits. A number that fails any of them is {@code bad_check_digit}; a state that is
 * not a Brazilian UF throws {@link InvalidStateRuleException} (reason {@code unknown_uf}).
 *
 * <p>The state is the {@link StateEnum} constant, the IBGE code ({@code 35}) or a string with the
 * code ({@code "35"}) or the UF abbreviation in any case ({@code "SP"}, {@code "sp"}), the {@code
 * StateInput} of the other languages. {@code meta().uf()} echoes the abbreviation back.
 */
public final class Ie extends AbstractValidatableDocument {
    private final StateEnum state;

    /**
     * Wraps a value to validate as an IE of {@code state}.
     *
     * @param value the IE, masked or not (São Paulo's rural producer IE keeps its leading {@code
     *     P}); {@code null} is reported as {@code invalid_format}
     * @param state the state
     * @throws InvalidStateRuleException when {@code state} is {@code null}
     */
    public Ie(String value, StateEnum state) {
        super(value);
        if (state == null) {
            throw new InvalidStateRuleException("ie", strip());
        }
        this.state = state;
    }

    /**
     * Wraps a value to validate as an IE of the state with the IBGE code {@code state}.
     *
     * @param value the IE, masked or not
     * @param state the IBGE code ({@code 35})
     * @throws InvalidStateRuleException when no state has that code
     */
    public Ie(String value, int state) {
        this(value, StateEnum.resolve(state).orElse(null));
    }

    /**
     * Wraps a value to validate as an IE of the state that {@code state} names.
     *
     * @param value the IE, masked or not
     * @param state the IBGE code ({@code "35"}) or the UF abbreviation in any case ({@code "SP"},
     *     {@code "sp"}), with surrounding whitespace allowed
     * @throws InvalidStateRuleException when {@code state} names no Brazilian UF
     */
    public Ie(String value, String state) {
        this(value, StateEnum.resolve(state).orElse(null));
    }

    /**
     * True when {@code value} is a valid IE of {@code state}, masked or not.
     *
     * @param value the IE as typed
     * @param state the state
     * @return whether it is valid
     * @throws InvalidStateRuleException when {@code state} is {@code null}
     */
    public static boolean isValid(String value, StateEnum state) {
        return new Ie(value, state).isValid();
    }

    /**
     * True when {@code value} is a valid IE of the state with the IBGE code {@code state}.
     *
     * @param value the IE as typed
     * @param state the IBGE code
     * @return whether it is valid
     * @throws InvalidStateRuleException when no state has that code
     */
    public static boolean isValid(String value, int state) {
        return new Ie(value, state).isValid();
    }

    /**
     * True when {@code value} is a valid IE of the state that {@code state} names.
     *
     * @param value the IE as typed
     * @param state the IBGE code or the UF abbreviation
     * @return whether it is valid
     * @throws InvalidStateRuleException when {@code state} names no Brazilian UF
     */
    public static boolean isValid(String value, String state) {
        return new Ie(value, state).isValid();
    }

    /**
     * Validates {@code value} as an IE of {@code state} and returns the rich result.
     *
     * @param value the IE as typed
     * @param state the state
     * @return the result
     * @throws InvalidStateRuleException when {@code state} is {@code null}
     */
    public static ValidationResult validate(String value, StateEnum state) {
        return new Ie(value, state).validate();
    }

    /**
     * Validates {@code value} as an IE of the state with the IBGE code {@code state}.
     *
     * @param value the IE as typed
     * @param state the IBGE code
     * @return the result
     * @throws InvalidStateRuleException when no state has that code
     */
    public static ValidationResult validate(String value, int state) {
        return new Ie(value, state).validate();
    }

    /**
     * Validates {@code value} as an IE of the state that {@code state} names.
     *
     * @param value the IE as typed
     * @param state the IBGE code or the UF abbreviation
     * @return the result
     * @throws InvalidStateRuleException when {@code state} names no Brazilian UF
     */
    public static ValidationResult validate(String value, String state) {
        return new Ie(value, state).validate();
    }

    /**
     * Returns the IE without separators (there is no IE mask yet); the state is still checked.
     *
     * @param value the IE as typed
     * @param state the state
     * @return the digits
     * @throws InvalidStateRuleException when {@code state} is {@code null}
     */
    public static String format(String value, StateEnum state) {
        return new Ie(value, state).format();
    }

    /**
     * Returns the IE without separators; the IBGE code is still checked.
     *
     * @param value the IE as typed
     * @param state the IBGE code
     * @return the digits
     * @throws InvalidStateRuleException when no state has that code
     */
    public static String format(String value, int state) {
        return new Ie(value, state).format();
    }

    /**
     * Returns the IE without separators; the state is still checked.
     *
     * @param value the IE as typed
     * @param state the IBGE code or the UF abbreviation
     * @return the digits
     * @throws InvalidStateRuleException when {@code state} names no Brazilian UF
     */
    public static String format(String value, String state) {
        return new Ie(value, state).format();
    }

    /**
     * Removes every character that is not an ASCII digit (the state plays no part, so it is not
     * asked).
     *
     * @param value the IE as typed
     * @return the digits, or {@code ""} for {@code null}
     */
    public static String strip(String value) {
        return new Ie(value, StateEnum.SP).strip();
    }

    /**
     * Generates a valid IE for {@code state}, unmasked, for test data: draws one of the state's
     * lengths, then the digits after its fixed leading ones, until the number passes validation.
     * Meant for test data, not a hot path.
     *
     * @param state the state
     * @return an IE that passes {@link #validate(String, StateEnum)}
     * @throws InvalidStateRuleException when {@code state} is {@code null}
     */
    public static String generate(StateEnum state) {
        if (state == null) {
            throw new InvalidStateRuleException();
        }
        Rules.Rule rule = Rules.RULES.get(state);
        String candidate = draw(rule);
        while (!isValid(candidate, state)) {
            candidate = draw(rule);
        }
        return candidate;
    }

    /**
     * Generates a valid IE for the state with the IBGE code {@code state}, unmasked.
     *
     * @param state the IBGE code
     * @return an IE that passes validation for that state
     * @throws InvalidStateRuleException when no state has that code
     */
    public static String generate(int state) {
        return generate(StateEnum.resolve(state).orElse(null));
    }

    /**
     * Generates a valid IE for the state that {@code state} names, unmasked.
     *
     * @param state the IBGE code or the UF abbreviation
     * @return an IE that passes validation for that state
     * @throws InvalidStateRuleException when {@code state} names no Brazilian UF
     */
    public static String generate(String state) {
        return generate(StateEnum.resolve(state).orElse(null));
    }

    /**
     * The state whose rule this IE is validated with.
     *
     * @return the state
     */
    public StateEnum state() {
        return state;
    }

    @Override
    public Ie denyList(Iterable<String> values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Ie denyList(String... values) {
        super.denyList(values);
        return this;
    }

    @Override
    public Ie allowList(Iterable<String> values) {
        super.allowList(values);
        return this;
    }

    @Override
    public Ie allowList(String... values) {
        super.allowList(values);
        return this;
    }

    @Override
    protected String documentName() {
        return "ie";
    }

    @Override
    protected Optional<ReasonCode> doValidate() {
        String digits = strip();
        Rules.Rule rule = Rules.RULES.get(state);
        boolean valid =
                rule.lengths().contains(digits.length())
                        && digits.startsWith(rule.prefix())
                        && digits.chars().distinct().count() > 1
                        && rule.check().test(digits, raw());
        return valid ? Optional.empty() : Optional.of(ReasonCode.BAD_CHECK_DIGIT);
    }

    /** The UF is known upfront (it picks the rule), so it is echoed back as metadata. */
    @Override
    protected DocumentMeta extractMeta(String normalized) {
        return DocumentMeta.builder().uf(state.name()).build();
    }

    /** One of the rule's lengths, then the digits after its fixed prefix. */
    private static String draw(Rules.Rule rule) {
        int length = rule.lengths().get(RandomSource.randomInt(0, rule.lengths().size() - 1));
        return RandomSource.randomDigits(length, rule.prefix());
    }
}
