/*
 * Copyright (c) 2026 Siemens AG
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.  IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 *
 */

package com.siemens.ct.exi.core.coder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import javax.xml.namespace.QName;

import junit.framework.TestCase;

import com.siemens.ct.exi.core.CodingMode;
import com.siemens.ct.exi.core.Constants;
import com.siemens.ct.exi.core.EXIBodyDecoder;
import com.siemens.ct.exi.core.EXIBodyEncoder;
import com.siemens.ct.exi.core.EXIFactory;
import com.siemens.ct.exi.core.EncodingOptions;
import com.siemens.ct.exi.core.FidelityOptions;
import com.siemens.ct.exi.core.context.GrammarContext;
import com.siemens.ct.exi.core.context.GrammarUriContext;
import com.siemens.ct.exi.core.context.QNameContext;
import com.siemens.ct.exi.core.datatype.StringDatatype;
import com.siemens.ct.exi.core.grammars.SchemaInformedGrammars;
import com.siemens.ct.exi.core.grammars.event.AttributeGeneric;
import com.siemens.ct.exi.core.grammars.event.Characters;
import com.siemens.ct.exi.core.grammars.event.EndDocument;
import com.siemens.ct.exi.core.grammars.event.EndElement;
import com.siemens.ct.exi.core.grammars.event.EventType;
import com.siemens.ct.exi.core.grammars.event.StartDocument;
import com.siemens.ct.exi.core.grammars.event.StartElement;
import com.siemens.ct.exi.core.grammars.event.StartElementGeneric;
import com.siemens.ct.exi.core.grammars.grammar.DocEnd;
import com.siemens.ct.exi.core.grammars.grammar.Document;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedDocContent;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedElement;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedFirstStartTag;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedGrammar;
import com.siemens.ct.exi.core.helpers.DefaultEXIFactory;
import com.siemens.ct.exi.core.values.StringValue;

/**
 * In strict mode an element that is not nillable has no xsi:nil production, so
 * the encoder writes the attribute with AT(*) if there is a wildcard.
 */
public class XsiNilWildcardCoreTest extends TestCase {

	public void testXsiNilTrue() throws Exception {
		for (CodingMode mode : CodingMode.values()) {
			for (boolean lexical : new boolean[] { false, true }) {
				assertRoundTrip(createFactory(mode, lexical), "r", "true", "");
			}
		}
	}

	public void testXsiNilFalse() throws Exception {
		for (CodingMode mode : CodingMode.values()) {
			for (boolean lexical : new boolean[] { false, true }) {
				assertRoundTrip(createFactory(mode, lexical), "r", "false", "a");
			}
		}
	}

	/**
	 * The encoder inserts xsi:type="xsd:anyType" when no built-in grammar may
	 * learn, which makes the grammar schema-informed.
	 */
	public void testInsertedXsiType() throws Exception {
		for (CodingMode mode : CodingMode.values()) {
			EXIFactory factory = createFactory(mode, false);
			factory.setMaximumNumberOfBuiltInProductions(0);
			assertRoundTrip(factory, "unknown", "true", "");
			assertRoundTrip(factory, "unknown", "false", "a");
		}
	}

	private static EXIFactory createFactory(CodingMode mode, boolean lexical)
			throws Exception {
		EXIFactory factory = DefaultEXIFactory.newInstance();
		factory.setGrammars(createGrammars());
		factory.setFidelityOptions(FidelityOptions.createStrict());
		factory.getFidelityOptions().setFidelity(
				FidelityOptions.FEATURE_LEXICAL_VALUE, lexical);
		factory.getEncodingOptions().setOption(
				EncodingOptions.INCLUDE_INSIGNIFICANT_XSI_NIL);
		factory.setCodingMode(mode);
		return factory;
	}

	/** Round trip of {@code <name xsi:nil="nil">characters</name>} */
	private static void assertRoundTrip(EXIFactory factory, String name,
			String nil, String characters) throws Exception {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		EXIBodyEncoder encoder = factory.createEXIBodyEncoder();
		encoder.setOutputStream(baos);
		encoder.encodeStartDocument();
		encoder.encodeStartElement("", name, null);
		encoder.encodeAttributeXsiNil(new StringValue(nil), null);
		if (characters.length() > 0) {
			encoder.encodeCharacters(new StringValue(characters));
		}
		encoder.encodeEndElement();
		encoder.encodeEndDocument();
		encoder.flush();

		EXIBodyDecoder decoder = factory.createEXIBodyDecoder();
		decoder.setInputStream(new ByteArrayInputStream(baos.toByteArray()));
		StringBuilder document = new StringBuilder();
		for (EventType next = decoder.next(); next != null; next = decoder
				.next()) {
			switch (next) {
			case START_DOCUMENT:
				decoder.decodeStartDocument();
				break;
			case START_ELEMENT:
			case START_ELEMENT_GENERIC:
				document.append('<').append(
						decoder.decodeStartElement().getLocalName());
				break;
			case ATTRIBUTE_XSI_TYPE:
				decoder.decodeAttributeXsiType();
				break;
			case ATTRIBUTE_GENERIC_UNDECLARED:
				// the inserted xsi:type
				assertEquals(Constants.XSI_TYPE, decoder.decodeAttribute()
						.getLocalName());
				break;
			case ATTRIBUTE_XSI_NIL:
				document.append(' ')
						.append(decoder.decodeAttributeXsiNil().getLocalName())
						.append('=').append(decoder.getAttributeValue());
				break;
			case ATTRIBUTE_GENERIC:
				document.append(' ')
						.append(decoder.decodeAttribute().getLocalName())
						.append('=').append(decoder.getAttributeValue());
				break;
			case CHARACTERS:
				document.append('>').append(decoder.decodeCharacters());
				break;
			case END_ELEMENT:
				decoder.decodeEndElement();
				document.append("/>");
				break;
			case END_DOCUMENT:
				decoder.decodeEndDocument();
				break;
			default:
				fail("Unexpected event " + next);
			}
		}
		assertEquals("<" + name + " nil=" + nil
				+ (characters.length() > 0 ? ">" + characters : "") + "/>",
				document.toString());
	}

	/**
	 * Builds the strict grammars of
	 * {@code <xs:element name="r">}, which is not nillable and has a string and
	 * {@code <xs:anyAttribute/>}, and gives xs:anyType the same grammar.
	 */
	private static SchemaInformedGrammars createGrammars() {
		QNameContext r = new QNameContext(0, 0, new QName("r"));
		QNameContext[] xsdNames = qNames(3, Constants.XML_SCHEMA_NS_URI,
				Constants.LOCAL_NAMES_XSD);
		GrammarUriContext[] uris = {
				new GrammarUriContext(0, "", new QNameContext[] { r }),
				new GrammarUriContext(1, Constants.XML_NS_URI, qNames(1,
						Constants.XML_NS_URI, Constants.LOCAL_NAMES_XML)),
				new GrammarUriContext(2,
						Constants.XML_SCHEMA_INSTANCE_NS_URI, qNames(2,
								Constants.XML_SCHEMA_INSTANCE_NS_URI,
								Constants.LOCAL_NAMES_XSI)),
				new GrammarUriContext(3, Constants.XML_SCHEMA_NS_URI, xsdNames) };

		SchemaInformedElement end = new SchemaInformedElement();
		end.addTerminalProduction(new EndElement());
		SchemaInformedFirstStartTag typeEmpty = new SchemaInformedFirstStartTag(
				end);
		typeEmpty.addTerminalProduction(new EndElement());
		SchemaInformedFirstStartTag start = new SchemaInformedFirstStartTag(end);
		SchemaInformedFirstStartTag rest = new SchemaInformedFirstStartTag(end);
		rest.addProduction(new Characters(new StringDatatype(null)), end);
		rest.addTerminalProduction(new EndElement());
		rest.setTypeEmpty(typeEmpty);
		start.addProduction(new AttributeGeneric(), rest);
		start.addProduction(new Characters(new StringDatatype(null)), end);
		start.addTerminalProduction(new EndElement());
		start.setTypeEmpty(typeEmpty);
		for (QNameContext xsdName : xsdNames) {
			if ("anyType".equals(xsdName.getLocalName())) {
				xsdName.setTypeGrammar(start);
			}
		}
		StartElement seR = new StartElement(r);
		seR.setGrammar(start);
		r.setGlobalStartElement(seR);

		DocEnd docEnd = new DocEnd("DocEnd");
		docEnd.addTerminalProduction(new EndDocument());
		SchemaInformedGrammar docContent = new SchemaInformedDocContent(
				"DocContent");
		docContent.addProduction(new StartElementGeneric(), docEnd);
		docContent.addProduction(seR, docEnd);
		Document document = new Document("Document");
		document.addProduction(new StartDocument(), docContent);

		int qNames = 1 + Constants.LOCAL_NAMES_XML.length
				+ Constants.LOCAL_NAMES_XSI.length + xsdNames.length;
		return new SchemaInformedGrammars(new GrammarContext(uris, qNames),
				document, null, null);
	}

	private static QNameContext[] qNames(int uriId, String uri,
			String[] localNames) {
		QNameContext[] qNames = new QNameContext[localNames.length];
		for (int n = 0; n < localNames.length; n++) {
			qNames[n] = new QNameContext(uriId, n, new QName(uri,
					localNames[n]));
		}
		return qNames;
	}
}
