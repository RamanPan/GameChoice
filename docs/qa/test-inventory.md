# Поимённая трассировка тестов к постановке

Сгенерировано `scripts/qa/report_coverage.py` после Maven. Номера относятся
к исходному DOCX из `docs/requirements/`. Детализация требований — [test-plan](../test-plan.md).

## Java: фактически исполненные test cases

| Suite / test case | Пункт постановки | Результат |
| --- | --- | --- |
| `ApplicationSmokeTest.unsafeRequestsWithoutCsrfAreRejected` | §7 — стек, запуск и конфигурация | passed |
| `ApplicationSmokeTest.healthIsPublicAndExposesOnlyUp` | §7 — стек, запуск и конфигурация | passed |
| `ApplicationSmokeTest.testProfileExplicitlyRunsWithoutPersistence` | §7 — стек, запуск и конфигурация | passed |
| `ApplicationSmokeTest.businessEndpointsRequireAuthentication` | §7 — стек, запуск и конфигурация | passed |
| `JwtConfigurationTest.validSignedTokenIsAcceptedAndAlgorithmIsRestricted` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.signatureFromAnotherKeyIsRejected` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[1]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[2]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[3]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[4]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[5]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[6]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[7]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[8]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.invalidClaimsAreRejected(String)[9]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.missingOrWeakKeysFailWithoutExposingTheirValue(String)[1]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.missingOrWeakKeysFailWithoutExposingTheirValue(String)[2]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.missingOrWeakKeysFailWithoutExposingTheirValue(String)[3]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `JwtConfigurationTest.missingOrWeakKeysFailWithoutExposingTheirValue(String)[4]` | §1 технические / §7 — JWT, секрет, TTL, роли | passed |
| `TransportValidationTest.oversizedCredentialsNeverReachPasswordHashing` | §1 технические / §7 — credentials, cookie, CSRF | passed |
| `TransportValidationTest.httpsCookieAndDeletionKeepPathDomainAndFlags` | §1 технические / §7 — credentials, cookie, CSRF | passed |
| `TransportValidationTest.encodedLoginPathStillIgnoresStaleCookie` | §1 технические / §7 — credentials, cookie, CSRF | passed |
| `PasswordPolicyTest.strengthAndBcryptByteLimitAreValidatedAndCredentialsAreRedacted` | §1 — валидация пароля и BCrypt-вход | passed |
| `CatalogAdminIntegrationTest.referencedGenreCannotBeDeletedFromProfile` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.missingRecordsInvalidIdsAndMissingUpdateVersionHaveCorrectErrors` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.deleteThroughAdminApiPreservesHistorySnapshotsAndOriginalIds` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[1]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[2]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[3]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[4]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[5]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[6]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[7]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[8]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[9]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[10]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[11]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[12]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[13]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[14]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.invalidNumericValuesAreRejectedWithoutWrites(String, String)[15]` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.genreCrudAndCaseInsensitiveNameAndVersionConflicts` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.referencedGenreCannotBeDeletedFromGame` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.createReadReplaceAndDeleteGameWithUnknownCriticAndAllRelations` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.metadataUrlsReferenceCodesAndRequiredFieldsAreValidated` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.routesRequireBearerAdminAndReferencesAreAvailableToUser` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.serviceLayerValidatesDtoWithoutController` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.serviceLayerAlsoRejectsUserWithoutHttpSecurity` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.nullableCriticAndBoundaryValuesAreAccepted` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogAdminIntegrationTest.staleVersionAndUnknownGenreDoNotPartiallyReplaceGame` | §3 / §6 / §8 — ADMIN CRUD и целостность | passed |
| `CatalogReadIntegrationTest.allowlistedOrderingUsesIdTieBreakCaseInsensitiveTitleAndNullsLast` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.emptyAndOutOfRangePagesHaveStableMetadata` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[1]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[2]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[3]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[4]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[5]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[6]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[7]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[8]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[9]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[10]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[11]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[12]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[13]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[14]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[15]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[16]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[17]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[18]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[19]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[20]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[21]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[22]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[23]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[24]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[25]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.invalidQueryValuesReturnSafe400(String, String)[26]` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.documentedBearerAccessAndReadOnlyRoutesAndReferenceEndpointsArePreserved` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.reversedRangesRepeatedScalarsUnknownKeysAndLongQAreRejected` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.orWithinCategoriesAndAndBetweenCategoriesWithInclusiveRanges` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.sqlCountIsBoundedForOneTenAndFiftyCardsAndDetail` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.cardsAndDetailExposeDemoProvenanceNullableRatingsAndCurrentReferences` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.caseInsensitiveSearchCoversTitleDescriptionAndEmptyQ` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `CatalogReadIntegrationTest.multipleGenreJoinsHaveOrSemanticsAndExactCountWithoutDuplicates` | §3 / §6 — поиск, фильтры, DTO и пагинация | passed |
| `DockerRequirementTest.dockerMustBeAvailableWhenExplicitlyRequired` | §7 / §8 — реальный PostgreSQL/Docker gate | passed |
| `PostgresPersistenceTest.historyRejectsSqlMutationWrongOwnerAndDuplicateRanks` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.resultSnapshotsAndRankingSurviveEditingAndDeletionOfGameAndScenario` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.criteriaRejectDuplicateCodeWrongTypeRangeWeightsAndNonFiniteTargets` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.emailAndGenreNamesAreUniqueAfterNormalizationAndForeignKeysRejectOrphans` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.emptyResultHistoryAlsoRejectsDeletion` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.repositoriesRoundTripRolesProfileAndAllCatalogCollectionsWithUnknownCritic` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.knownCriticRequiresSourceAndDateAndCollectionValuesAreUnique` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.mutableAggregatesRejectLostUpdates` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.scenarioStoresEightCriteriaAndQueriesAreScopedToOwner` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[1]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[2]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[3]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[4]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[5]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[6]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[7]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[8]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[9]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[10]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[11]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.catalogCheckConstraintsRejectInvalidValues(String, String)[12]` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.equalityIsStableAcrossPersistAndDetachedHibernateProxy` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `PostgresPersistenceTest.liquibaseCreatesAllTablesAndSecondLoadDoesNotDuplicateChangesOrRoles` | §3 технические / §7 — JPA, Liquibase, ограничения, история | passed |
| `CatalogBrowserIntegrationTest.staleGenreRetryDoesNotSilentlyAcquireCurrentVersion` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CatalogBrowserIntegrationTest.adminValidationAndReferencesRenderAtFields` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CatalogBrowserIntegrationTest.guestCatalogEmptyAndStaticFallback` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CatalogBrowserIntegrationTest.roleAndCsrfCannotBeBypassed` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CatalogBrowserIntegrationTest.genreManagementAndReferencedDeleteConflict` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CatalogBrowserIntegrationTest.guestFiltersNullRatingsAndPageLinksRetainQuery` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CatalogBrowserIntegrationTest.nativeGetFormEmptyOptionalRangesDoNotBecomeInvalidNumbers` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CatalogBrowserIntegrationTest.adminCreatesEditsAndDeletesRealGame` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CatalogBrowserIntegrationTest.paginationPreservesLiteralPlusInSearch` | §3 / §5 / §8 — SSR каталог/ADMIN | passed |
| `CriterionScalePolicyTest.scalarScalesAreFixedByGoalNotCatalog(CriterionCode, String, String)[1]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.scalarScalesAreFixedByGoalNotCatalog(CriterionCode, String, String)[2]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.scalarScalesAreFixedByGoalNotCatalog(CriterionCode, String, String)[3]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.scalarScalesAreFixedByGoalNotCatalog(CriterionCode, String, String)[4]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.scalarScalesAreFixedByGoalNotCatalog(CriterionCode, String, String)[5]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.scalarScalesAreFixedByGoalNotCatalog(CriterionCode, String, String)[6]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.scalarScalesAreFixedByGoalNotCatalog(CriterionCode, String, String)[7]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.rangeZeroWidthAndNarrowRangeHaveScaleOne` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.rejectsWrongDirectionShapeBoundsPrecisionAndWeightEvenWhenDisabled` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[1]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[2]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[3]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[4]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[5]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[6]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[7]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[8]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[9]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[10]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.invalidValuesCannotReachScales(CriterionCode, String)[11]` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `CriterionScalePolicyTest.extremeExponentCannotOverflowPrecisionLimit` | §2 / §4.1 — фиксированные положительные масштабы | passed |
| `ScenarioBrowserIntegrationTest.noAlternativesAndTechnicalFailureAreDifferentStates` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.csrfAndOwnershipApplyToEveryAction` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.rendersEightGoalsAndWorkingMutationForms` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.noAlternativesExplainsEveryHardFilterInRussian` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.editWeightDoesNotRefreshFrozenGenreNamesAndStaleVersionStaysStale` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.sixAndEightActiveRunAndReceiptAreOwnerScoped` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.invalidRangeAndEmptyGenresKeepFieldValuesAndNeverRun` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.resultsCompareThreeHistoryAndFrozenFacts` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.savesAllEightGoalsFiltersAndCopiesIndependentScenario` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioBrowserIntegrationTest.fiveGoalsSaveAsDraftButRunIsRejectedBeforeEngine` | §1 / §5 / §8 — цели, SSR, сравнение и ownership | passed |
| `ScenarioIntegrationTest.explicitSnapshotReplacementAndFilterRoundTripNormalizeDuplicates` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.rangeDirectionDuplicatesAndTargetConflictsAreRejected` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.excludedIdsUnknownOwnerFieldsFractionalWeightAndNumericEnumsAreRejected` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.unauthenticatedApiIs401` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.enablingSixthCriterionMakesDraftReadyAndPrepared` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.childOnlyChangeDirtiesParentAndPersistsCanonicalConverter` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.enabledGenreRequiresNonemptyExistingSnapshotEvenInDraft` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.deleteThroughApiPreservesExistingImmutableResultSnapshot` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.listingIsOwnerScopedPagedAndStableAndBounded` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.evenAdminCannotAccessAnyForeignOperation` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.fiveActiveSaveAsDraftButPreparationRejects` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.patchNullBlankNameAndMissingVersionAreRejected` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.copyHasNewIdentityIndependentGoalsAndFrozenGenreLabel` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.filterVocabularyIsValidated(String, String)[1]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.filterVocabularyIsValidated(String, String)[2]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.filterVocabularyIsValidated(String, String)[3]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.filterVocabularyIsValidated(String, String)[4]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.referencedGenreCannotBeDeletedByAdminAndAggregateIsLoadedTogether` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.sixThroughEightActivePrepareWithPositiveReadyScalesAndNoDisabledGoals(int)[1]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.sixThroughEightActivePrepareWithPositiveReadyScalesAndNoDisabledGoals(int)[2]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.sixThroughEightActivePrepareWithPositiveReadyScalesAndNoDisabledGoals(int)[3]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.deleteRemovesCriteriaAndSnapshotButNotOtherScenario` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.noProfilePreferencesAreReadOrChanged` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.invalidGoalValuesAre400(CriterionCode, String)[1]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.invalidGoalValuesAre400(CriterionCode, String)[2]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.invalidGoalValuesAre400(CriterionCode, String)[3]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.invalidGoalValuesAre400(CriterionCode, String)[4]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.invalidGoalValuesAre400(CriterionCode, String)[5]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.invalidGoalValuesAre400(CriterionCode, String)[6]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.invalidGoalValuesAre400(CriterionCode, String)[7]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.invalidGoalValuesAre400(CriterionCode, String)[8]` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioIntegrationTest.crudAllEightTypesVersionAndReplacement` | §1 / §2 / §3 — сценарии, фильтры, snapshot и права | passed |
| `ScenarioValidatorTest.genreDeletedAfterInitialValidationCannotSilentlyDisappearFromSnapshot` | §2 полнота / §3 — согласованность жанрового snapshot | passed |
| `SelectionPipelineIntegrationTest.syntheticTwoHundredCandidatesPerformance` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.realPipelineHistoryOwnershipAndRecalculation` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.fiveGoalsCannotRunAndNoPythonIsInvoked` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.reproducibleScoresAndScenarioGenreSnapshotIgnoreProfile` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.deletionDuringEngineDoesNotDestroyInputSnapshotOrOriginalIds` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.unknownAgeIsExcludedAndModeCategoryIsAnded` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.filterOrWithinAndBetweenAndMultipleReasons` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.databaseFailureRollsBackResultAndEveryItem` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.manualMinimaxScoresMatchPythonExample` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.disabledCriteriaAreFrozenButNotComputed` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.emptyAndEngineFailureAreDistinctAndNoFailureRowIsStored` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.snapshotRemainsConsistentDuringConcurrentCatalogCommit` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `SelectionPipelineIntegrationTest.apiRequiresBearerAndRejectsOwnerInjection` | §2 / §4.2–4.3 / §6–8 — pipeline, история, транзакции | passed |
| `AuthSecurityIntegrationTest.errorsUseOneSafeFormatFor400401403404And500` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.htmlRequiresCookieAndCsrfAndNeverUsesBearerHeader` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.loginReturnsFixedDtoAndWrongUnknownAndDisabledAccountsHaveSameFailure` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.browserRegistrationValidationIsAccessibleAndDoesNotEchoPassword` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.cookieSessionAndQueryTokenNeverAuthenticateApiAndBadBearerDoesNotFallBack` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.browserLoginCookieFlagsCsrfSessionIsolationAndLogoutAreEnforced` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.profilePatchUsesOnlyPrincipalAndValidCatalogReferences` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.malformedExpiredAndForgedJwtReceiveGeneric401` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.registrationCreatesUserRoleProfileAndBcryptAndRejectsCaseInsensitiveDuplicate` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.userIsDeniedAdminAndAdminPassesSecurityToUnimplemented404` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.registrationValidationRejectsBadEmailWeakPasswordsAndAdminAssignment` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.cookieOnlyMutationsAndCredentialsAreNotLogged(CapturedOutput)` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.oversizedBrowserCredentialsAreRejectedSafely` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.actualBrowserProfileLoginUpdateAndLogout` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.apiLogoutDoesNotClaimRevocation` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.csrfRenderedByThymeleafWorksWithoutTestTokenPostprocessor` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `AuthSecurityIntegrationTest.staleProfileReferencesRemainVisibleAndRequireExplicitRemoval` | §1 / §6–8 — BCrypt, JWT/CSRF, профиль, роли, ошибки | passed |
| `PythonSelectionEngineTest.closedAdapterRejectsCalls` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.emptyCandidatesRemainNoAlternatives` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.childStderrIsNotLeakedToLogsOrClient(CapturedOutput)` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.oversizedStderrCannotDeadlock` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.realPythonMatchesManualExample` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.nonzeroExitWithStderrIsControlled` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.timeoutKillsSleepingProcess` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.rejectsInconsistentResultsFromOtherwiseRealEngine` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.oversizedOutputCannotDeadlock` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.rejectsTimeoutAboveFiveSeconds` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.timeoutAtFiveSecondsTerminatesPidAndAdapterCanBeReused` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.stdinLimitRejectsBeforeLaunch` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.invalidJsonIsControlled` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.admissionIsBoundedAndCloseKillsActiveChild` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |
| `PythonSelectionEngineTest.missingStatusAndRankingAreRejected` | §4.3 / §7 / §8 — ProcessBuilder, JSON, timeout, лимиты | passed |

Итог Java: passed=227, failed=0, errors=0, skipped=0.

## Python: все определения unittest

Список строится из AST, сам по себе не доказывает исполнение.
Реальные результаты двух запусков unittest записаны в [test-plan](../test-plan.md).

| Test method | Пункт постановки |
| --- | --- |
| `SelectionEngineTest.test_manual_minimax_is_not_weighted_sum_and_ties_use_sum` | §4.1–4.3 / §8 — минимакс и CLI |
| `SelectionEngineTest.test_weight_changes_winner` | §4.1–4.3 / §8 — минимакс и CLI |
| `SelectionEngineTest.test_candidate_permutation_does_not_change_result_or_mutate_input` | §4.1–4.3 / §8 — минимакс и CLI |
| `SelectionEngineTest.test_one_json_stdout_and_exit_zero` | §4.1–4.3 / §8 — минимакс и CLI |
| `SelectionEngineTest.test_bad_json_is_safe_error_not_empty_result` | §4.1–4.3 / §8 — минимакс и CLI |
| `SelectionEngineTest.test_nonzero_json_number_cannot_silently_underflow_to_zero` | §4.1–4.3 / §8 — минимакс и CLI |
| `DeviationTest.test_upper_below_equal_above` | §4.1 / §8 — четыре типа нежелательного отклонения |
| `DeviationTest.test_lower_below_equal_above` | §4.1 / §8 — четыре типа нежелательного отклонения |
| `DeviationTest.test_exact_below_equal_above` | §4.1 / §8 — четыре типа нежелательного отклонения |
| `DeviationTest.test_range_inside_both_boundaries_below_above` | §4.1 / §8 — четыре типа нежелательного отклонения |
| `DeviationTest.test_degenerate_range_is_exact` | §4.1 / §8 — четыре типа нежелательного отклонения |
| `DeviationTest.test_unknown_goal_type_is_not_silently_treated_as_range` | §4.1 / §8 — четыре типа нежелательного отклонения |
| `RankingTest.test_different_units_and_scale_are_explained` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_scales_are_used_verbatim_not_recomputed` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_z_precedes_sum_even_when_sum_is_smaller` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_numeric_game_id_breaks_full_tie` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_bigint_ids_are_not_rounded_to_float_for_comparison` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_nearby_distinct_scores_are_not_rounded_or_epsilon_tied` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_all_candidate_and_goal_permutations_are_identical` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_identical_request_repeated_is_reproducible` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_six_seven_and_eight_goals_work_with_extra_known_values` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_fully_satisfied_goals_have_zero_z_and_sum` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_empty_is_no_alternatives_with_exclusion_count` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_zero_width_hours_uses_supplied_scale_one` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `RankingTest.test_exact_fraction_reference_for_many_integer_candidates` | §4.1–4.2 / §8 — масштабы, веса и порядок (z,S,gameId) |
| `ValidationTest.test_top_level_types_required_fields_and_unknown_fields` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_schema_version_is_exact_integer_one` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_scenario_id_is_uuid_string` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_goal_count_six_to_eight_even_with_empty_candidates` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_duplicate_and_unknown_criterion_codes` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_each_code_requires_its_fixed_direction` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_weight_integer_one_to_five_and_no_bool` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_positive_finite_scale_no_null_bool_nan_infinity` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_scalar_requires_target_without_range` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_unused_target_fields_may_be_null` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_range_requires_both_bounds_without_target` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_goal_domains` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_goal_required_fields_and_no_enabled_flag` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_candidates_shape_unknown_fields_and_missing_values` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_missing_each_active_value_is_error_not_implicit_zero` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_null_bool_strings_and_nonfinite_candidate_values` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_candidate_domain_ranges` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_duplicate_game_ids_and_id_type_bounds` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_excluded_count_nonnegative_java_integer` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ValidationTest.test_extremely_large_integer_is_rejected_without_overflow` | §1 цели / §2 / §4.3 / §7 — строгий JSON и конечность |
| `ProtocolAndNumericTest.test_empty_malformed_trailing_documents_and_invalid_utf8` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_duplicate_object_keys_are_rejected` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_json_nan_infinity_and_numeric_exponent_overflow` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_nonfinite_values_in_unused_fields_are_not_ignored` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_valid_excluded_count_survives_other_validation_error` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_invalid_excluded_count_is_zero_in_error` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_intermediate_multiplication_overflow_is_avoided` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_representable_subnormal_weighted_deviation_is_not_lost` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_unrepresentable_weighted_overflow_is_safe_error` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_unrepresentable_positive_weighted_underflow_is_safe_error` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_finite_terms_with_overflowing_sum_are_safe_error` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_no_alternatives_cli_exit_zero_stderr_empty` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_cli_candidate_and_goal_order_produces_identical_bytes` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_json_whitespace_and_signed_zero_are_supported` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_deeply_nested_json_is_safe_error` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
| `ProtocolAndNumericTest.test_unexpected_internal_exception_has_safe_error_and_exit_one` | §4.3 / §7 / §8 — протокол, безопасность и численные границы |
