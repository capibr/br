export default {
    extends: ['@commitlint/config-conventional'],
    rules: {
        'scope-enum': [
            2,
            'always',
            ['core', 'cpf', 'cnpj', 'pix', 'ie', 'js', 'php', 'ci', 'deps', 'docs', 'spec'],
        ],
        'scope-empty': [1, 'never'],
    },
};
