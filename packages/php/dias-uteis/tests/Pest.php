<?php

declare(strict_types=1);

// Configuração do Pest: os testes deste pacote ficam em tests/Unit e não pedem nenhuma.

// Run every test away from UTC, so a calculation that leaked the default time zone would move
// dates by a day and fail.
date_default_timezone_set('Asia/Tokyo');
