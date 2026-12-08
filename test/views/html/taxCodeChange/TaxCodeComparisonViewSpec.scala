/*
 * Copyright 2023 HM Revenue & Customs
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

package views.html.taxCodeChange

import controllers.routes
import play.api.i18n.Messages
import play.twirl.api.HtmlFormat
import uk.gov.hmrc.tai.model.TaxYear
import uk.gov.hmrc.tai.model.domain.income.OtherBasisOfOperation
import uk.gov.hmrc.tai.model.domain.{TaxCodeChange, TaxCodeRecord}
import uk.gov.hmrc.tai.util.viewHelpers.TaiViewSpec
import uk.gov.hmrc.tai.util.{HtmlFormatter, TaxYearRangeUtil => Dates}
import uk.gov.hmrc.tai.viewModels.taxCodeChange.TaxCodeChangeViewModel

import java.time.LocalDate

class TaxCodeComparisonViewSpec extends TaiViewSpec {

  val startDate: LocalDate              = TaxYear().start
  val taxCodeRecord1: TaxCodeRecord     = TaxCodeRecord(
    "1185L",
    startDate,
    startDate.plusMonths(1),
    OtherBasisOfOperation,
    "Pension 1",
    pensionIndicator = true,
    Some("1234"),
    primary = true,
    1
  )
  val taxCodeRecord2: TaxCodeRecord     =
    taxCodeRecord1.copy(
      startDate = startDate,
      endDate = startDate.plusMonths(1),
      employerName = "Ongoing Pension",
      payrollNumber = None,
      employmentId = 2
    )
  val taxCodeRecord3: TaxCodeRecord     =
    taxCodeRecord2.copy(
      taxCode = "1190L",
      startDate = startDate.plusMonths(1),
      endDate = TaxYear().end
    )
  val taxCodeRecord4: TaxCodeRecord     = taxCodeRecord1.copy(
    taxCode = "BR",
    startDate = startDate.plusMonths(1),
    endDate = TaxYear().end,
    employerName = "New Pension",
    payrollNumber = Some("Payroll Number"),
    employmentId = 3
  )
  val taxCodeRecord5: TaxCodeRecord     = taxCodeRecord1.copy(
    employerName = "Ceased Employment",
    pensionIndicator = false,
    payrollNumber = Some("Payroll Number"),
    employmentId = 5
  )
  val taxCodeRecord6: TaxCodeRecord     = taxCodeRecord1.copy(
    employerName = "New Employment",
    startDate = startDate.plusMonths(1),
    endDate = TaxYear().end,
    pensionIndicator = false,
    payrollNumber = Some("Payroll Number"),
    employmentId = 6
  )
  val taxCodeChange: TaxCodeChange      =
    TaxCodeChange(
      List(taxCodeRecord1, taxCodeRecord2, taxCodeRecord5),
      List(taxCodeRecord3, taxCodeRecord4, taxCodeRecord6)
    )
  val viewModel: TaxCodeChangeViewModel =
    TaxCodeChangeViewModel(taxCodeChange, Map[String, BigDecimal](), maybeUserName = None)

  private val taxCodeComparison            = inject[TaxCodeComparisonView]
  override def view: HtmlFormat.Appendable = taxCodeComparison(viewModel, appConfig)

  def testTaxCodeRecordFormat(record: TaxCodeRecord): Unit = {
    doc                must haveHeadingH3WithText(record.employerName)
    doc                must haveClassWithText(
      Messages("taxCode.change.yourTaxCodeChanged.from", Dates.formatDate(record.startDate)),
      "tax-code-change__date"
    )
    doc(view).toString must include(record.taxCode)

    doc must haveClassWithText(
      Messages("taxCode.change.yourTaxCodeChanged.whatTaxCodeMeans", record.taxCode),
      "govuk-details__summary"
    )

    for (
      explanation <- TaxCodeChangeViewModel
                       .getTaxCodeExplanations(record, Map[String, BigDecimal](), "current", appConfig)
                       .descriptionItems
    ) {

      doc must haveH2HeadingWithText(explanation._1)
      doc must haveParagraphWithText(explanation._2)
    }
  }

  "tax code comparison" should {
    behave like pageWithBackLink()

    behave like pageWithTitle(
      s"We changed your tax code on ${HtmlFormatter.htmlNonBroken(Dates.formatDate(viewModel.changeDate)).replaceAll("\u00A0", " ")}"
    )

    "displays the table with 3 title headings tax code section title" in {
      doc must haveTableThWithClassAndText("govuk-table__header", "Employer or pension")
      doc must haveTableThWithClassAndText("govuk-table__header", "Previous tax codes")
      doc must haveTableThWithClassAndText("govuk-table__header", "New tax codes")
    }

    "displays a row with an employer name and previous tax code and pension no longer used message" in {
      val row = doc.getElementById(s"employment-${taxCodeRecord1.employmentId}").text()
      row must include(taxCodeRecord1.employerName)
      row must include(taxCodeRecord1.taxCode)
      row must include("No longer used for Income Tax")
    }

    "displays a row with an employer name previous and new tax code" in {
      val row = doc.getElementById(s"employment-${taxCodeRecord2.employmentId}").text()
      row must include(taxCodeRecord2.employerName)
      row must include(taxCodeRecord2.taxCode)
      row must include(taxCodeRecord3.taxCode)
    }

    "displays a row with a pension name and new tax code and pension started message" in {
      val row = doc.getElementById(s"employment-${taxCodeRecord4.employmentId}").text()
      row must include(taxCodeRecord4.employerName)
      row must include(taxCodeRecord4.taxCode)
      row must include("Pension started")
    }

    "displays a row with an employer name and previous tax code and employment ended message" in {
      val row = doc.getElementById(s"employment-${taxCodeRecord5.employmentId}").text()
      row must include(taxCodeRecord5.employerName)
      row must include(taxCodeRecord5.taxCode)
      row must include("Employment ended")
    }

    "displays a row with an employer name and new tax code and employment started message" in {
      val row = doc.getElementById(s"employment-${taxCodeRecord6.employmentId}").text()
      row must include(taxCodeRecord6.employerName)
      row must include(taxCodeRecord6.taxCode)
      row must include("Employment started")
    }

    "display a link linking to the 'check your tax-free amount page" in {
      doc must haveLinkElement(
        "" +
          "check-your-tax-button",
        routes.TaxCodeChangeController.yourTaxFreeAmount().url,
        Messages("taxCode.change.yourTaxCodeChanged.checkYourTaxButton")
      )
    }

    "display tax code change reasons" when {
      "primary employments have changed" in {
        val viewModel: TaxCodeChangeViewModel =
          TaxCodeChangeViewModel(
            taxCodeChange,
            Map.empty,
            Seq("a reason", "another reason"),
            isAGenericReason = false,
            maybeUserName = None
          )

        val view: HtmlFormat.Appendable = taxCodeComparison(viewModel, appConfig)
        doc(view) must haveClassCount("tax-code-reason", 2)
      }

      "display a generic tax code reason" in {
        val viewModel: TaxCodeChangeViewModel =
          TaxCodeChangeViewModel(taxCodeChange, Map.empty, Seq("a reason", "another reason"), maybeUserName = None)

        val view: HtmlFormat.Appendable = taxCodeComparison(viewModel, appConfig)
        doc(view) must haveClassCount("tax-code-reason", 1)
      }
    }
  }
}
