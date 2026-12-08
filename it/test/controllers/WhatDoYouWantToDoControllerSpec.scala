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

package controllers

import com.github.tomakehurst.wiremock.client.WireMock.{get, notFound, ok, urlEqualTo, urlMatching}
import play.api.Application
import play.api.http.Status.OK
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import play.api.test.FakeRequest
import play.api.test.Helpers.{GET, contentAsString, defaultAwaitTimeout, route, status, writeableOf_AnyContentAsEmpty}
import uk.gov.hmrc.http.SessionKeys
import uk.gov.hmrc.tai.model.TaxYear
import uk.gov.hmrc.tai.model.domain.*
import uk.gov.hmrc.tai.model.domain.income.{Live, Week1Month1BasisOfOperation}
import uk.gov.hmrc.tai.util.TaxYearRangeUtil.formatDate
import utils.JsonGenerator.{taxCodeChangeJson, taxCodeIncomesJson}
import utils.{FileHelper, IntegrationSpec}

import java.time.LocalDate
import scala.util.Random

class WhatDoYouWantToDoControllerSpec extends IntegrationSpec {
  private val fandfDelegationUrl = s"/delegation/get"
  val url                        = "/check-income-tax/what-do-you-want-to-do"
  private val personUrl          = s"/citizen-details/$generatedNino/designatory-details"
  private val startTaxYear       = TaxYear().start.getYear

  override lazy val app: Application = new GuiceApplicationBuilder().build()

  override def beforeEach(): Unit = {
    super.beforeEach()
    server.stubFor(
      get(urlEqualTo(fandfDelegationUrl))
        .willReturn(notFound())
    )
  }

  "show the WhatDoYouWantToDo page" should {
    lazy val app = new GuiceApplicationBuilder()
      .configure(
        "auditing.enabled"                           -> "false",
        "microservice.services.auth.port"            -> server.port(),
        "microservice.services.pertax.port"          -> server.port(),
        "microservice.services.tai.port"             -> server.port(),
        "microservice.services.citizen-details.port" -> server.port(),
        "microservice.services.fandf.port"           -> server.port()
      )
      .build()

    server.stubFor(
      get(urlEqualTo(personUrl))
        .willReturn(ok(FileHelper.loadFile("./it/resources/personDetails.json")))
    )

    val emp1        = Employment(
      "employer1",
      Live,
      None,
      Some(LocalDate.of(2016, 6, 9)),
      None,
      "taxNumber",
      "payeNumber",
      1,
      None,
      hasPayrolledBenefit = false,
      receivingOccupationalPension = false,
      EmploymentIncome
    )
    val employments = Json.obj("data" -> Json.obj("employments" -> Seq(emp1)))
    server.stubFor(
      get(urlEqualTo(s"/tai/$generatedNino/employments/years/$startTaxYear"))
        .willReturn(ok(Json.toJson(employments).toString))
    )

    "not see the tax code banner" when {
      "the user has no tax code mismatch and no tax code change" in {
        server.stubFor(
          get(urlEqualTo(personUrl))
            .willReturn(ok(FileHelper.loadFile("./it/resources/personDetails.json")))
        )

        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/employments/years/$startTaxYear"))
            .willReturn(ok(Json.toJson(employments).toString))
        )

        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/tax-account/tax-code-change/exists"))
            .willReturn(ok("false"))
        )

        val request =
          FakeRequest(GET, url).withSession(SessionKeys.authToken -> "Bearer 1")

        val result = route(app, request).get
        contentAsString(result) mustNot include("We changed your tax code on")
      }

      "the user has a tax code mismatch and no reported tax code change" in {
        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/tax-account/$startTaxYear/income/tax-code-incomes"))
            .willReturn(
              ok(taxCodeIncomesJson)
            )
        )

        server.stubFor(
          get(urlEqualTo(personUrl))
            .willReturn(ok(FileHelper.loadFile("./it/resources/personDetails.json")))
        )

        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/employments/years/$startTaxYear"))
            .willReturn(ok(Json.toJson(employments).toString))
        )

        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/tax-account/tax-code-change/exists"))
            .willReturn(ok("false"))
        )

        val request =
          FakeRequest(GET, url).withSession(SessionKeys.authToken -> "Bearer 1")

        val result = route(app, request).get
        contentAsString(result) mustNot include("We changed your tax code on")
      }

    }
    "see the tax code change banner with the latest tax code change date" when {

      val startYear     = 2023
      val numberOfYears = Random.between(2, 10)

      def taxCodeRecord(year: Int) = TaxCodeRecord(
        s"${year}X",
        TaxYear.apply(year).start,
        TaxYear.apply(year).end,
        Week1Month1BasisOfOperation,
        s"employer$year",
        pensionIndicator = false,
        None,
        primary = true,
        employmentId = 1
      )

      lazy val taxCodeChange: TaxCodeChange = {
        val previousYears = (startYear - numberOfYears until startYear).map(taxCodeRecord).toList
        val currentYears  = (startYear - numberOfYears to startYear).map(taxCodeRecord).toList
        TaxCodeChange(previousYears, currentYears)
      }

      "the user has a tax code change and mismatch with more than 1 confirmed tax code" in {
        server.stubFor(
          get(urlEqualTo(personUrl))
            .willReturn(ok(FileHelper.loadFile("./it/resources/personDetails.json")))
        )

        server.stubFor(
          get(urlMatching(s"/tai/$generatedNino/employments/years/.*"))
            .willReturn(ok(Json.toJson(employments).toString))
        )
        server.stubFor(
          get(urlMatching(s"/tai/$generatedNino/employments-only/years/.*"))
            .willReturn(ok(Json.toJson(employments).toString))
        )

        val taxAccountSummary = Json.obj("data" -> Json.toJson(TaxAccountSummary(0, 0, 0, 0, 0)))
        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/tax-account/$startYear/summary"))
            .willReturn(ok(Json.toJson(taxAccountSummary).toString))
        )
        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/tax-account/${startYear + 1}/summary"))
            .willReturn(ok(Json.toJson(taxAccountSummary).toString))
        )

        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/tax-account/tax-code-change/exists"))
            .willReturn(ok("true"))
        )

        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/tax-account/tax-code-change"))
            .willReturn(
              ok(taxCodeChangeJson(taxCodeChange))
            )
        )

        server.stubFor(
          get(urlEqualTo(s"/tai/$generatedNino/tax-account/$startYear/income/tax-code-incomes"))
            .willReturn(
              ok(taxCodeIncomesJson)
            )
        )

        val request =
          FakeRequest(GET, url).withSession(SessionKeys.authToken -> "Bearer 1")

        val result = route(app, request).get
        status(result) mustBe OK
        contentAsString(result)                        must include("We changed your tax code on")
        contentAsString(result).replace("\u00A0", " ") must include(formatDate(taxCodeRecord(startYear).startDate))
      }
    }
  }
}
