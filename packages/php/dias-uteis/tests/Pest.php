<?php

declare(strict_types=1);

/*
|--------------------------------------------------------------------------
| Test Case
|--------------------------------------------------------------------------
*/

// uses(Tests\TestCase::class)->in('Feature');

// Run every test away from UTC, so a calculation that leaked the default time zone would move
// dates by a day and fail.
date_default_timezone_set('Asia/Tokyo');
