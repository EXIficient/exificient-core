/*
 * Copyright (c) 2027 Siemens AG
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
import com.siemens.ct.exi.core.FidelityOptions;
import com.siemens.ct.exi.core.context.GrammarContext;
import com.siemens.ct.exi.core.context.GrammarUriContext;
import com.siemens.ct.exi.core.context.QNameContext;
import com.siemens.ct.exi.core.grammars.SchemaInformedGrammars;
import com.siemens.ct.exi.core.grammars.event.CharactersGeneric;
import com.siemens.ct.exi.core.grammars.event.EndDocument;
import com.siemens.ct.exi.core.grammars.event.EndElement;
import com.siemens.ct.exi.core.grammars.event.EventType;
import com.siemens.ct.exi.core.grammars.event.StartDocument;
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
 * When the limit of built-in productions is reached, the encoder can insert
 * xsi:type="xsd:anyType" in a start tag only, not after characters.
 */
public class MixedContentGrammarLimitCoreTest extends TestCase {

	public void testCharacters() throws Exception {
		for (CodingMode mode : CodingMode.values()) {
			for (boolean prefixes : new boolean[] { false, true }) {
				for (int limit = -1; limit < 5; limit++) {
					EXIFactory factory = DefaultEXIFactory.newInstance();
					factory.setGrammars(createGrammars());
					factory.setFidelityOptions(FidelityOptions.createDefault());
					factory.getFidelityOptions().setFidelity(
							FidelityOptions.FEATURE_PREFIX, prefixes);
					factory.setCodingMode(mode);
					factory.setMaximumNumberOfBuiltInProductions(limit);
					assertEquals(mode + " " + prefixes + " " + limit,
							"<a>1<b></b></a>",
							decode(factory, encode(factory)));
				}
			}
		}
	}

	private static byte[] encode(EXIFactory factory) throws Exception {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		EXIBodyEncoder encoder = factory.createEXIBodyEncoder();
		encoder.setOutputStream(baos);
		encoder.encodeStartDocument();
		encoder.encodeStartElement("", "a", "");
		encoder.encodeCharacters(new StringValue("1"));
		encoder.encodeStartElement("", "b", "");
		encoder.encodeEndElement();
		encoder.encodeEndElement();
		encoder.encodeEndDocument();
		encoder.flush();
		return baos.toByteArray();
	}

	private static String decode(EXIFactory factory, byte[] exi)
			throws Exception {
		EXIBodyDecoder decoder = factory.createEXIBodyDecoder();
		decoder.setInputStream(new ByteArrayInputStream(exi));
		StringBuilder document = new StringBuilder();
		for (EventType next = decoder.next(); next != null; next = decoder
				.next()) {
			switch (next) {
			case START_DOCUMENT:
				decoder.decodeStartDocument();
				break;
			case START_ELEMENT:
			case START_ELEMENT_GENERIC:
			case START_ELEMENT_GENERIC_UNDECLARED:
				document.append('<')
						.append(decoder.decodeStartElement().getLocalName())
						.append('>');
				break;
			case NAMESPACE_DECLARATION:
				decoder.decodeNamespaceDeclaration();
				break;
			case ATTRIBUTE_XSI_TYPE:
				decoder.decodeAttributeXsiType();
				break;
			case ATTRIBUTE_GENERIC_UNDECLARED:
				// the inserted xsi:type
				assertEquals(Constants.XSI_TYPE, decoder.decodeAttribute()
						.getLocalName());
				break;
			case CHARACTERS:
			case CHARACTERS_GENERIC:
			case CHARACTERS_GENERIC_UNDECLARED:
				document.append(decoder.decodeCharacters());
				break;
			case END_ELEMENT:
			case END_ELEMENT_UNDECLARED:
				document.append("</")
						.append(decoder.decodeEndElement().getLocalName())
						.append('>');
				break;
			case END_DOCUMENT:
				decoder.decodeEndDocument();
				break;
			default:
				fail("Unexpected event " + next);
			}
		}
		return document.toString();
	}

	/**
	 * Builds the grammars of a schema that declares no elements. The grammar of
	 * xsd:anyType has no attributes.
	 */
	private static SchemaInformedGrammars createGrammars() {
		QNameContext[] xsdNames = qNames(3, Constants.XML_SCHEMA_NS_URI,
				Constants.LOCAL_NAMES_XSD);
		GrammarUriContext[] uris = {
				new GrammarUriContext(0, "", new QNameContext[0]),
				new GrammarUriContext(1, Constants.XML_NS_URI, qNames(1,
						Constants.XML_NS_URI, Constants.LOCAL_NAMES_XML)),
				new GrammarUriContext(2,
						Constants.XML_SCHEMA_INSTANCE_NS_URI, qNames(2,
								Constants.XML_SCHEMA_INSTANCE_NS_URI,
								Constants.LOCAL_NAMES_XSI)),
				new GrammarUriContext(3, Constants.XML_SCHEMA_NS_URI, xsdNames) };

		SchemaInformedElement content = new SchemaInformedElement();
		content.addProduction(new StartElementGeneric(), content);
		content.addTerminalProduction(new EndElement());
		content.addProduction(new CharactersGeneric(), content);
		SchemaInformedFirstStartTag anyType = new SchemaInformedFirstStartTag(
				content);
		anyType.addProduction(new StartElementGeneric(), content);
		anyType.addTerminalProduction(new EndElement());
		anyType.addProduction(new CharactersGeneric(), content);
		for (QNameContext xsdName : xsdNames) {
			if ("anyType".equals(xsdName.getLocalName())) {
				xsdName.setTypeGrammar(anyType);
			}
		}

		DocEnd docEnd = new DocEnd("DocEnd");
		docEnd.addTerminalProduction(new EndDocument());
		SchemaInformedGrammar docContent = new SchemaInformedDocContent(
				"DocContent");
		docContent.addProduction(new StartElementGeneric(), docEnd);
		Document document = new Document("Document");
		document.addProduction(new StartDocument(), docContent);

		int qNames = Constants.LOCAL_NAMES_XML.length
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
