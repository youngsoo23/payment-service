package com.study.payment;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.study.payment", importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleBoundaryTest {

	@ArchTest
	static final ArchRule inventoryIsUsedOnlyThroughApplication = noClasses().that()
		.resideOutsideOfPackage("com.study.payment.inventory..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("com.study.payment.inventory.api..", "com.study.payment.inventory.domain..",
				"com.study.payment.inventory.infra..");

	@ArchTest
	static final ArchRule orderIsUsedOnlyThroughApplication = noClasses().that()
		.resideOutsideOfPackage("com.study.payment.order..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("com.study.payment.order.api..", "com.study.payment.order.domain..",
				"com.study.payment.order.infra..");

	@ArchTest
	static final ArchRule paymentIsUsedOnlyThroughApplication = noClasses().that()
		.resideOutsideOfPackage("com.study.payment.payment..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("com.study.payment.payment.api..", "com.study.payment.payment.domain..",
				"com.study.payment.payment.infra..");

	@ArchTest
	static final ArchRule lowerModulesDoNotDependOnPayment = noClasses().that()
		.resideInAnyPackage("com.study.payment.order..", "com.study.payment.inventory..", "com.study.payment.pg..",
				"com.study.payment.common..")
		.should()
		.dependOnClassesThat()
		.resideInAPackage("com.study.payment.payment..");

	@ArchTest
	static final ArchRule paymentDoesNotDependOnInventory = noClasses().that()
		.resideInAPackage("com.study.payment.payment..")
		.should()
		.dependOnClassesThat()
		.resideInAPackage("com.study.payment.inventory..");

	@ArchTest
	static final ArchRule pgImplementationsAreHidden = noClasses().that()
		.resideOutsideOfPackage("com.study.payment.pg..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("com.study.payment.pg.toss..", "com.study.payment.pg.mock..");

	@ArchTest
	static final ArchRule pgDoesNotDependOnBusinessModules = noClasses().that()
		.resideInAPackage("com.study.payment.pg..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("com.study.payment.order..", "com.study.payment.inventory..");

	@ArchTest
	static final ArchRule inventoryDoesNotDependOnOrder = noClasses().that()
		.resideInAPackage("com.study.payment.inventory..")
		.should()
		.dependOnClassesThat()
		.resideInAPackage("com.study.payment.order..");

	@ArchTest
	static final ArchRule commonDoesNotDependOnBusinessModules = noClasses().that()
		.resideInAPackage("com.study.payment.common..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("com.study.payment.order..", "com.study.payment.inventory..", "com.study.payment.pg..");

	@ArchTest
	static final ArchRule domainDoesNotDependOnOuterLayers = noClasses().that()
		.resideInAPackage("..domain..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("com.study.payment.*.api..", "com.study.payment.*.infra..",
				"com.study.payment.*.application..");

}
