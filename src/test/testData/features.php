<?php

$featuresEnv = env('FEATURES_ENV', 'local');

return [
    'env'      => $featuresEnv,
    'frontend' => [// Listed first.
        'NEW_SEARCH' => $featuresEnv !== 'production',
    ],
    'backend' => [
        // Section heading
        'FAST_EXPORT'    => true, // Released
        /**
         * Deploy instructions:
         *
         * - Back up first.
         */
        'ENCRYPT_EMAILS' => $featuresEnv !== 'production', // Runs a migration
        'CACHE_LOOKUPS'  => $featuresEnv !== 'production',
        'NEW_BADGES'     => false,
        'REMOVE_ALIASES' => ! in_array($featuresEnv, ['production', 'testing'], true), // Keep tests
        'NEW_SEARCH'     => $featuresEnv !== 'production',
    ],
];
