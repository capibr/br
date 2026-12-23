"""Motivos, legíveis por máquina, pelos quais uma validação falha."""

from __future__ import annotations

from enum import Enum


class ReasonCode(str, Enum):
    """Motivo, legível por máquina, pelo qual uma validação falhou.

    Códigos estáveis em snake_case, iguais em todas as linguagens, feitos para o
    tratamento no código e para servir de chave de tradução; nunca traduza o código
    em si. Os valores são os mesmos do ``ReasonCode`` do TypeScript e do enum
    ``ReasonCode`` do PHP, conferidos pelos testes de paridade (``spec/`` na raiz do
    repositório). Por ser um enum de ``str``, um membro é igual ao seu código:
    ``ReasonCode.DENIED == "denied"``.

    Os membros seguem a ordem de ``spec/schema/reasons.json``. Quando mais de um
    poderia se aplicar, o resultado é determinístico e igual em todas as linguagens:

    1. Um valor que não é ``str`` é ``invalid_format``, antes das listas (como no
       TypeScript, em que quem chama de JavaScript puro pode passar qualquer coisa).
    2. Depois vêm as listas de quem chama: um valor da lista de permissão é válido e
       um da lista de bloqueio é ``denied``, digam o que disserem as verificações.
    3. Então cada validador faz as suas verificações e informa a primeira que falha.
       Um documento pode ordená-las como a sua regra pede (o CPF verifica
       ``known_invalid`` antes dos dígitos verificadores, que todo CPF de dígitos
       repetidos satisfaz).
    """

    INVALID_FORMAT = "invalid_format"
    """Caracteres ou formato errados (não dígitos, separadores errados, alfabeto errado)."""

    WRONG_LENGTH = "wrong_length"
    """Caracteres do tipo certo, mas na quantidade errada."""

    BAD_CHECK_DIGIT = "bad_check_digit"
    """Formato e tamanho certos, mas o dígito verificador não confere."""

    UNKNOWN_UF = "unknown_uf"
    """A UF indicada não é uma unidade federativa válida do Brasil."""

    KNOWN_INVALID = "known_invalid"
    """Uma sequência reservada que nunca é emitida (por exemplo, 111.111.111-11)."""

    DENIED = "denied"
    """O valor está na lista de bloqueio de quem chamou."""

    def __str__(self) -> str:
        """O próprio código, igual em toda versão do Python (o 3.11 mudou o padrão)."""
        return self.value
