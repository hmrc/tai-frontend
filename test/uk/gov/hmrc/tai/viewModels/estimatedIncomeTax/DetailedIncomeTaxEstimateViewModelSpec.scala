/*
 * Copyright 2025 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.tai.viewModels.estimatedIncomeTax

import controllers.routes
import org.scalacheck.Arbitrary.arbitrary
import org.scalacheck.Gen
import org.scalatest.prop.TableDrivenPropertyChecks
import org.scalatestplus.scalacheck.ScalaCheckDrivenPropertyChecks
import play.api.i18n.Messages
import uk.gov.hmrc.tai.model.domain.calculation.CodingComponent
import uk.gov.hmrc.tai.model.domain.income._
import uk.gov.hmrc.tai.model.domain.tax._
import uk.gov.hmrc.tai.model.domain.{ChildBenefit => _, DoubleTaxationRelief => _, MaintenancePayments => _, _}
import uk.gov.hmrc.tai.service.estimatedIncomeTax.EstimatedIncomeTaxService
import uk.gov.hmrc.tai.util.MoneyPounds
import uk.gov.hmrc.tai.util.constants.BandTypesConstants
import uk.gov.hmrc.tai.viewModels.{HelpLink, TaxSummaryLabel}
import utils.BaseSpec
import views.html.includes.link

class DetailedIncomeTaxEstimateViewModelSpec
    extends BaseSpec
    with TableDrivenPropertyChecks
    with ScalaCheckDrivenPropertyChecks {

  "DetailedIncomeTaxEstimateViewModel" when {

    "looking at dividends" when {

      "totalDividendIncome is called" must {

        "return the total income from dividends" in {
          val taxBand =
            Seq(TaxBand(bandType = "", code = "", income = 100, tax = 0, lowerBand = None, upperBand = None, rate = 20))

          val incomeCategories = Seq(
            IncomeCategory(NonSavingsIncomeCategory, 0, 1000, 10, taxBand),
            IncomeCategory(UntaxedInterestIncomeCategory, 0, 2000, 20, taxBand),
            IncomeCategory(ForeignDividendsIncomeCategory, 0, 3000, 4000, taxBand),
            IncomeCategory(ForeignInterestIncomeCategory, 0, 4000, 30, taxBand),
            IncomeCategory(BankInterestIncomeCategory, 0, 5000, 40, taxBand),
            IncomeCategory(UkDividendsIncomeCategory, 0, 6000, 5000, taxBand)
          )

          EstimatedIncomeTaxService.totalDividendIncome(incomeCategories) mustEqual 9000

        }
      }

      "taxFreeDividendAllowance is called" must {
        "return the tax free dividend allowance when there is one" in {

          val taxBand = Seq(
            TaxBand(
              bandType = BandTypesConstants.DividendZeroRate,
              code = "",
              income = 100,
              tax = 0,
              lowerBand = None,
              upperBand = Some(5000),
              rate = 20
            ),
            TaxBand(
              bandType = BandTypesConstants.PersonalSavingsRate,
              code = "",
              income = 100,
              tax = 0,
              lowerBand = None,
              upperBand = Some(5000),
              rate = 20
            ),
            TaxBand(
              bandType = BandTypesConstants.StarterSavingsRate,
              code = "",
              income = 100,
              tax = 0,
              lowerBand = None,
              upperBand = Some(5000),
              rate = 20
            )
          )

          val incomeCategories = Seq(
            IncomeCategory(NonSavingsIncomeCategory, 0, 1000, 10, taxBand),
            IncomeCategory(UntaxedInterestIncomeCategory, 0, 2000, 20, taxBand),
            IncomeCategory(ForeignDividendsIncomeCategory, 0, 3000, 4000, taxBand),
            IncomeCategory(ForeignInterestIncomeCategory, 0, 4000, 30, taxBand),
            IncomeCategory(BankInterestIncomeCategory, 0, 5000, 40, taxBand),
            IncomeCategory(UkDividendsIncomeCategory, 0, 6000, 5000, taxBand)
          )

          DetailedIncomeTaxEstimateViewModel.taxFreeDividendAllowance(incomeCategories) mustEqual 5000

        }

        "return zero free dividend allowance when there is not one" in {

          val taxBand = Seq(
            TaxBand(
              bandType = BandTypesConstants.PersonalSavingsRate,
              code = "",
              income = 100,
              tax = 0,
              lowerBand = None,
              upperBand = Some(5000),
              rate = 20
            ),
            TaxBand(
              bandType = BandTypesConstants.StarterSavingsRate,
              code = "",
              income = 100,
              tax = 0,
              lowerBand = None,
              upperBand = Some(5000),
              rate = 20
            )
          )

          val incomeCategories = Seq(
            IncomeCategory(UkDividendsIncomeCategory, 0, 6000, 5000, taxBand)
          )

          DetailedIncomeTaxEstimateViewModel.taxFreeDividendAllowance(incomeCategories) mustEqual 0

        }
      }

      "return all dividend bands that have an income" in {

        val taxBands         = Seq(
          TaxBand(
            bandType = BandTypesConstants.DividendZeroRate,
            code = "",
            income = 100,
            tax = 0,
            lowerBand = None,
            upperBand = Some(5000),
            rate = 0
          ),
          TaxBand(
            bandType = BandTypesConstants.DividendBasicRate,
            code = "",
            income = 100,
            tax = 0,
            lowerBand = None,
            upperBand = Some(5000),
            rate = 10
          ),
          TaxBand(
            bandType = BandTypesConstants.DividendHigherRate,
            code = "",
            income = 100,
            tax = 0,
            lowerBand = None,
            upperBand = Some(5000),
            rate = 20
          ),
          TaxBand(
            bandType = BandTypesConstants.DividendAdditionalRate,
            code = "",
            income = 100,
            tax = 0,
            lowerBand = None,
            upperBand = Some(5000),
            rate = 30
          )
        )
        val incomeCategories = Seq(
          IncomeCategory(UkDividendsIncomeCategory, 0, 6000, 0, taxBands)
        )
        val totalTax         = TotalTax(100, incomeCategories, None, None, None, None)
        val model            =
          DetailedIncomeTaxEstimateViewModel(
            totalTax,
            taxCodeIncomes,
            taxCodeSummary,
            Seq.empty,
            nonTaxCodeIncome,
            false
          )

        model.dividends must contain theSameElementsAs taxBands

      }
    }

    "looking at property income" when {

      "return property income bands that have an income and the total property income" in {

        val basicRateBand  = TaxBand("B", "BR", 10270, 2259.40, Some(0), Some(37700), 22)
        val higherRateBand = TaxBand("D0", "D0", 4730, 1986.60, Some(37700), Some(125140), 42)
        val unusedBand     = TaxBand("D1", "D1", 0, 0, Some(125140), None, 47)

        val incomeCategories = Seq(
          IncomeCategory(PropertyIncomeCategory, 4246, 15000, 15000, Seq(basicRateBand, higherRateBand, unusedBand))
        )
        val totalTax         = TotalTax(100, incomeCategories, None, None, None, None)
        val model            =
          DetailedIncomeTaxEstimateViewModel(
            totalTax,
            taxCodeIncomes,
            taxCodeSummary,
            Seq.empty,
            nonTaxCodeIncome,
            false
          )

        model.propertyIncome must contain theSameElementsAs Seq(basicRateBand, higherRateBand)
        model.totalPropertyIncome mustBe BigDecimal(15000)
      }

      "not include property income bands in the non-savings bands" in {

        val propertyBand     = TaxBand("B", "BR", 2036, 447.92, Some(0), Some(37700), 22)
        val incomeCategories = Seq(IncomeCategory(PropertyIncomeCategory, 447.92, 2036, 2036, Seq(propertyBand)))
        val totalTax         = TotalTax(100, incomeCategories, None, None, None, None)
        val model            =
          DetailedIncomeTaxEstimateViewModel(
            totalTax,
            taxCodeIncomes,
            taxCodeSummary,
            Seq.empty,
            nonTaxCodeIncome,
            false
          )

        model.nonSavings must not contain propertyBand
      }

      "return no property income when there is no property income category" in {

        val totalTax = TotalTax(100, Seq.empty, None, None, None, None)
        val model    =
          DetailedIncomeTaxEstimateViewModel(
            totalTax,
            taxCodeIncomes,
            taxCodeSummary,
            Seq.empty,
            nonTaxCodeIncome,
            false
          )

        model.propertyIncome mustBe empty
        model.totalPropertyIncome mustBe BigDecimal(0)
      }
    }

    "looking at savings" when {

      "containsHSR1orHSR2 is called" must {

        val nonHigherTaxBandGen: Gen[TaxBand] = for {
          bandType  <- Gen.oneOf(
                         BandTypesConstants.StarterSavingsRate,
                         BandTypesConstants.PersonalSavingsRate,
                         BandTypesConstants.SavingsBasicRate
                       )
          code      <- arbitrary[String]
          income    <- Gen.chooseNum(0, 100000).map(BigDecimal(_))
          tax       <- Gen.chooseNum(0, 100000).map(BigDecimal(_))
          lowerBand <- Gen.option(Gen.chooseNum(0, 100000).map(BigDecimal(_)))
          upperBand <- Gen.option(Gen.chooseNum(0, 100000).map(BigDecimal(_)))
          rate      <- Gen.chooseNum(0, 100000).map(BigDecimal(_))
        } yield TaxBand(bandType, code, income, tax, lowerBand, upperBand, rate)

        val higherTaxBandGen: Gen[TaxBand] = for {
          bandType  <- Gen.oneOf(
                         BandTypesConstants.SavingsHigherRate,
                         BandTypesConstants.SavingsAdditionalRate
                       )
          code      <- arbitrary[String]
          income    <- Gen.chooseNum(0, 100000).map(BigDecimal(_))
          tax       <- Gen.chooseNum(0, 100000).map(BigDecimal(_))
          lowerBand <- Gen.option(Gen.chooseNum(0, 100000).map(BigDecimal(_)))
          upperBand <- Gen.option(Gen.chooseNum(0, 100000).map(BigDecimal(_)))
          rate      <- Gen.chooseNum(0, 100000).map(BigDecimal(_))
        } yield TaxBand(bandType, code, income, tax, lowerBand, upperBand, rate)

        "return true when the sequence contains HSR1 or HSR2" in {

          val gen: Gen[Seq[TaxBand]] = for {
            higherBands    <- Gen.nonEmptyListOf(higherTaxBandGen)
            nonHigherBands <- Gen.listOf(nonHigherTaxBandGen)
          } yield higherBands ++ nonHigherBands

          forAll(gen) { (taxBands: Seq[TaxBand]) =>
            DetailedIncomeTaxEstimateViewModel.containsHRS1orHRS2(taxBands) mustEqual true
          }
        }

        "return false when the sequence does not contain HSR1 or HSR2" in {

          val gen: Gen[Seq[TaxBand]] =
            Gen.listOf[TaxBand](nonHigherTaxBandGen)

          forAll(gen) { (taxBands: Seq[TaxBand]) =>
            DetailedIncomeTaxEstimateViewModel.containsHRS1orHRS2(taxBands) mustEqual false
          }
        }
      }

    }

    "createAdditionalTaxTable is called" must {

      "return additional tax detail rows" when {

        "there are additional tax due" in {
          val otherTaxDue      = Seq(
            TaxAdjustmentComponent(ExcessGiftAidTax, 100),
            TaxAdjustmentComponent(ExcessWidowsAndOrphans, 100),
            TaxAdjustmentComponent(PensionPaymentsAdjustment, 200),
            TaxAdjustmentComponent(ChildBenefit, 300)
          )
          val totalTax         =
            TotalTax(0, Seq.empty[IncomeCategory], None, Some(tax.TaxAdjustment(700, otherTaxDue)), None, None)
          val codingComponents = Seq(
            CodingComponent(UnderPaymentFromPreviousYear, None, 100, "", Some(10)),
            CodingComponent(EstimatedTaxYouOweThisYear, None, 0, "", Some(50)),
            CodingComponent(OutstandingDebt, None, 150, "")
          )

          val result = DetailedIncomeTaxEstimateViewModel.createAdditionalTaxTable(codingComponents, totalTax)

          result mustBe Seq(
            AdditionalTaxDetailRow(
              TaxSummaryLabel(
                Messages("tai.taxCalc.UnderpaymentPreviousYear.title"),
                Some(
                  HelpLink(
                    Messages("what.is.underpayment"),
                    controllers.routes.UnderpaymentFromPreviousYearController.underpaymentExplanation().url.toString,
                    "underPaymentFromPreviousYear"
                  )
                )
              ),
              10
            ),
            AdditionalTaxDetailRow(
              TaxSummaryLabel(
                Messages("tai.taxcode.deduction.type-45"),
                Some(
                  HelpLink(
                    Messages("what.is.tax.estimation"),
                    controllers.routes.PotentialUnderpaymentController.potentialUnderpaymentPage().url.toString,
                    "estimatedTaxOwedLink"
                  )
                )
              ),
              50
            ),
            AdditionalTaxDetailRow(TaxSummaryLabel(Messages("tai.taxCalc.OutstandingDebt.title")), 150),
            AdditionalTaxDetailRow(TaxSummaryLabel(Messages("tai.taxCalc.hicbc.title")), 300),
            AdditionalTaxDetailRow(TaxSummaryLabel(Messages("tai.taxCalc.excessGiftAidTax.title")), 100),
            AdditionalTaxDetailRow(TaxSummaryLabel(Messages("tai.taxCalc.excessWidowsAndOrphans.title")), 100),
            AdditionalTaxDetailRow(TaxSummaryLabel(Messages("tai.taxCalc.pensionPaymentsAdjustment.title")), 200)
          )
        }
      }

      "return empty row" when {

        "there is no additional tax due" in {
          val totalTax = TotalTax(0, Seq.empty[IncomeCategory], None, None, None)

          val result = DetailedIncomeTaxEstimateViewModel.createAdditionalTaxTable(Seq.empty[CodingComponent], totalTax)

          result mustBe Seq.empty[AdditionalTaxDetailRow]
        }
      }
    }

    "createReductionsTable is called" must {

      "include a pension tax allowance row for both zero and nonzero amounts" in {
        val totalTax = TotalTax(0, Seq.empty[IncomeCategory], None, None, None)

        Seq(BigDecimal(0), BigDecimal(1234.56)).foreach { amount =>
          val components = Seq(CodingComponent(PensionTaxAllowance, None, amount, "", None))

          DetailedIncomeTaxEstimateViewModel.createReductionsTable(components, totalTax) mustBe Seq(
            ReductionTaxRow(
              Messages("pension.tax.allowance.description"),
              amount,
              Messages("pension.tax.allowance.title")
            )
          )
        }
      }

      "not include a pension tax allowance row when the component is absent" in {
        val totalTax   = TotalTax(0, Seq.empty[IncomeCategory], None, None, None)
        val components = Seq(CodingComponent(BRDifferenceTaxReduction, None, 100, "", None))

        DetailedIncomeTaxEstimateViewModel.createReductionsTable(components, totalTax) mustBe empty
      }

      "return reduction tax table" when {

        "there are components present which can reduce the tax" in {

          val alreadyTaxedAtSource = Seq(
            TaxAdjustmentComponent(TaxOnBankBSInterest, 100),
            TaxAdjustmentComponent(TaxCreditOnUKDividends, 200),
            TaxAdjustmentComponent(TaxCreditOnForeignInterest, 300),
            TaxAdjustmentComponent(TaxCreditOnForeignIncomeDividends, 400)
          )

          val reliefsGivingBackTax = Seq(
            TaxAdjustmentComponent(EnterpriseInvestmentSchemeRelief, 500),
            TaxAdjustmentComponent(ConcessionalRelief, 600),
            TaxAdjustmentComponent(MaintenancePayments, 700),
            TaxAdjustmentComponent(MarriedCouplesAllowance, 800),
            TaxAdjustmentComponent(DoubleTaxationRelief, 900)
          )

          val taxReliefComponent = Seq(
            TaxAdjustmentComponent(GiftAidPaymentsRelief, 1000),
            TaxAdjustmentComponent(PersonalPensionPaymentRelief, 1100)
          )

          val totalTax = TotalTax(
            0,
            Seq.empty[IncomeCategory],
            Some(tax.TaxAdjustment(3500, reliefsGivingBackTax)),
            None,
            Some(tax.TaxAdjustment(1000, alreadyTaxedAtSource)),
            Some(100),
            Some(tax.TaxAdjustment(2100, taxReliefComponent))
          )

          val codingComponents = Seq(
            CodingComponent(MarriedCouplesAllowanceMAE, None, 1200, "", None)
          )

          val tabIndexLink = link(
            url = routes.YourTaxCodeController.taxCodes().url,
            copy = Messages("tai.taxCollected.atSource.marriageAllowance.description.linkText"),
            tabindexMinusOne = true
          )

          val result: Seq[ReductionTaxRow] =
            DetailedIncomeTaxEstimateViewModel.createReductionsTable(codingComponents, totalTax)

          result mustBe Seq(
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.otherIncome.description"),
              100,
              Messages("tai.taxCollected.atSource.otherIncome.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.dividends.description", 10),
              200,
              Messages("tai.taxCollected.atSource.dividends.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.bank.description", 20),
              100,
              Messages("tai.taxCollected.atSource.bank.title")
            ),
            ReductionTaxRow(
              Messages(
                "tai.taxCollected.atSource.marriageAllowance.description",
                MoneyPounds(1200).quantity,
                tabIndexLink
              ),
              800,
              Messages("tai.taxCollected.atSource.marriageAllowance.title")
            ),
            ReductionTaxRow(
              Messages(
                "tai.taxCollected.atSource.maintenancePayments.description",
                MoneyPounds(1200).quantity,
                routes.YourTaxCodeController.taxCodes().url
              ),
              700,
              Messages("tai.taxCollected.atSource.maintenancePayments.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.enterpriseInvestmentSchemeRelief.description"),
              500,
              Messages("tai.taxCollected.atSource.enterpriseInvestmentSchemeRelief.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.concessionalRelief.description"),
              600,
              Messages("tai.taxCollected.atSource.concessionalRelief.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.doubleTaxationRelief.description"),
              900,
              Messages("tai.taxCollected.atSource.doubleTaxationRelief.title")
            ),
            ReductionTaxRow(Messages("gift.aid.tax.relief", 0, 1000), 1000, Messages("gift.aid.savings")),
            ReductionTaxRow(
              Messages("personal.pension.payment.relief", 0, 1100),
              1100,
              Messages("personal.pension.payments")
            )
          )
        }

        "there is a BRD tax charge" in {

          val taxReliefComponent = Seq(
            TaxAdjustmentComponent(GiftAidPaymentsRelief, 1000)
          )

          val totalTax = TotalTax(
            0,
            Seq.empty[IncomeCategory],
            None,
            None,
            None,
            Some(100),
            Some(tax.TaxAdjustment(2100, taxReliefComponent))
          )

          val codingComponents = Seq(
            CodingComponent(BRDifferenceTaxCharge, None, 100, "", None)
          )

          val result: Seq[ReductionTaxRow] =
            DetailedIncomeTaxEstimateViewModel.createReductionsTable(codingComponents, totalTax)

          result mustBe Seq(
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.otherIncome.description"),
              100,
              Messages("tai.taxCollected.atSource.otherIncome.title")
            ),
            ReductionTaxRow(
              Messages("gift.aid.tax.relief.brd.charge", 0, 1000, 100),
              1000,
              Messages("gift.aid.savings")
            )
          )
        }
        "there is a BRD reduction" in {

          val alreadyTaxedAtSource = Seq(
            TaxAdjustmentComponent(TaxOnBankBSInterest, 100),
            TaxAdjustmentComponent(TaxCreditOnUKDividends, 200),
            TaxAdjustmentComponent(TaxCreditOnForeignInterest, 300),
            TaxAdjustmentComponent(TaxCreditOnForeignIncomeDividends, 400)
          )

          val reliefsGivingBackTax = Seq(
            TaxAdjustmentComponent(EnterpriseInvestmentSchemeRelief, 500),
            TaxAdjustmentComponent(ConcessionalRelief, 600),
            TaxAdjustmentComponent(MaintenancePayments, 700),
            TaxAdjustmentComponent(MarriedCouplesAllowance, 800),
            TaxAdjustmentComponent(DoubleTaxationRelief, 900)
          )

          val taxReliefComponent = Seq(
            TaxAdjustmentComponent(GiftAidPaymentsRelief, 1000),
            TaxAdjustmentComponent(PersonalPensionPaymentRelief, 1100)
          )

          val totalTax = TotalTax(
            0,
            Seq.empty[IncomeCategory],
            Some(tax.TaxAdjustment(3500, reliefsGivingBackTax)),
            None,
            Some(tax.TaxAdjustment(1000, alreadyTaxedAtSource)),
            Some(100),
            Some(tax.TaxAdjustment(2100, taxReliefComponent))
          )

          val codingComponents = Seq(
            CodingComponent(MarriedCouplesAllowanceMAE, None, 1200, "", None),
            CodingComponent(BRDifferenceTaxReduction, None, 100, "", None)
          )

          val tabIndexLink = link(
            url = routes.YourTaxCodeController.taxCodes().url,
            copy = Messages("tai.taxCollected.atSource.marriageAllowance.description.linkText"),
            tabindexMinusOne = true
          )

          val result: Seq[ReductionTaxRow] =
            DetailedIncomeTaxEstimateViewModel.createReductionsTable(codingComponents, totalTax)

          result mustBe Seq(
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.otherIncome.description"),
              100,
              Messages("tai.taxCollected.atSource.otherIncome.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.dividends.description", 10),
              200,
              Messages("tai.taxCollected.atSource.dividends.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.bank.description", 20),
              100,
              Messages("tai.taxCollected.atSource.bank.title")
            ),
            ReductionTaxRow(
              Messages(
                "tai.taxCollected.atSource.marriageAllowance.description",
                MoneyPounds(1200).quantity,
                tabIndexLink
              ),
              800,
              Messages("tai.taxCollected.atSource.marriageAllowance.title")
            ),
            ReductionTaxRow(
              Messages(
                "tai.taxCollected.atSource.maintenancePayments.description",
                MoneyPounds(1200).quantity,
                routes.YourTaxCodeController.taxCodes().url
              ),
              700,
              Messages("tai.taxCollected.atSource.maintenancePayments.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.enterpriseInvestmentSchemeRelief.description"),
              500,
              Messages("tai.taxCollected.atSource.enterpriseInvestmentSchemeRelief.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.concessionalRelief.description"),
              600,
              Messages("tai.taxCollected.atSource.concessionalRelief.title")
            ),
            ReductionTaxRow(
              Messages("tai.taxCollected.atSource.doubleTaxationRelief.description"),
              900,
              Messages("tai.taxCollected.atSource.doubleTaxationRelief.title")
            ),
            ReductionTaxRow(
              Messages("gift.aid.tax.relief.brd.reduction", 0, 1000, 100),
              1000,
              Messages("gift.aid.savings")
            ),
            ReductionTaxRow(
              Messages("personal.pension.payment.relief", 0, 1100),
              1100,
              Messages("personal.pension.payments")
            )
          )
        }
      }

      "return empty reduction tax table" when {

        "there is no reduction in tax" in {

          val totalTax = TotalTax(0, Seq.empty[IncomeCategory], None, None, None)
          val result   = DetailedIncomeTaxEstimateViewModel.createReductionsTable(Seq.empty[CodingComponent], totalTax)

          result mustBe Seq.empty[ReductionTaxRow]
        }
      }
    }

    "return tax bands from all categories" in {
      val taxBand          =
        Seq(TaxBand(bandType = "", code = "", income = 100, tax = 0, lowerBand = None, upperBand = None, rate = 20))
      val incomeCategories = Seq(
        IncomeCategory(NonSavingsIncomeCategory, 0, 1000, 0, taxBand),
        IncomeCategory(UntaxedInterestIncomeCategory, 0, 2000, 0, taxBand),
        IncomeCategory(ForeignDividendsIncomeCategory, 0, 3000, 0, taxBand),
        IncomeCategory(ForeignInterestIncomeCategory, 0, 4000, 0, taxBand),
        IncomeCategory(BankInterestIncomeCategory, 0, 5000, 0, taxBand),
        IncomeCategory(UkDividendsIncomeCategory, 0, 6000, 0, taxBand)
      )
      val totalTax         = TotalTax(100, incomeCategories, None, None, None, None)

      val model =
        DetailedIncomeTaxEstimateViewModel(totalTax, taxCodeIncomes, taxCodeSummary, Seq.empty, nonTaxCodeIncome, false)

      model.nonSavings mustEqual Seq(
        TaxBand(BandTypesConstants.TaxFreeAllowanceBand, "", 0, 0, Some(0), None, 0)
      ) ++ taxBand
      model.savings mustEqual taxBand ++ taxBand ++ taxBand
      model.dividends mustEqual taxBand ++ taxBand
    }

    "additional Income Tax Self Assessment text" should {
      "be returned when Non-Coded Income is present" in {
        val nonTaxCodeIncome = NonTaxCodeIncome(None, List(OtherNonTaxCodeIncome(NonCodedIncome, None, 0, "")))
        val model            =
          DetailedIncomeTaxEstimateViewModel(
            totalTax,
            taxCodeIncomes,
            taxCodeSummary,
            Seq.empty,
            nonTaxCodeIncome,
            false
          )

        model.selfAssessmentAndPayeText mustEqual Some(messagesApi("tai.estimatedIncome.selfAssessmentAndPayeText"))
      }

      "not returned when Non-Coded Income is absent" in {
        val nonTaxCodeIncome = NonTaxCodeIncome(None, List.empty)
        val model            =
          DetailedIncomeTaxEstimateViewModel(
            totalTax,
            taxCodeIncomes,
            taxCodeSummary,
            Seq.empty,
            nonTaxCodeIncome,
            false
          )

        model.selfAssessmentAndPayeText mustEqual None
      }
    }

  }

  private val totalTax         = TotalTax(100, Seq.empty[IncomeCategory], None, None, None)
  private val taxCodeIncomes   = Seq.empty[TaxCodeIncome]
  private val taxCodeSummary   = TaxAccountSummary(0, 0, 0, 0, 0, 0, 0)
  private val nonTaxCodeIncome = NonTaxCodeIncome(None, Seq.empty)

  val basicModel =
    DetailedIncomeTaxEstimateViewModel(totalTax, taxCodeIncomes, taxCodeSummary, Seq.empty, nonTaxCodeIncome, false)

}
