/**
 * Business days in Brazil, counting the national and state holidays and the optional days off:
 * {@link io.github.capibr.diasuteis.DiasUteis}.
 */
module io.github.capibr.diasuteis {
    requires io.github.capibr.feriados;

    exports io.github.capibr.diasuteis;
}
