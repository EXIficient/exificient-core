/*
 * Copyright (c) 2007-2018 Siemens AG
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

package com.siemens.ct.exi.core.helpers;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.namespace.QName;

import com.siemens.ct.exi.core.CodingMode;
import com.siemens.ct.exi.core.Constants;
import com.siemens.ct.exi.core.DecodingOptions;
import com.siemens.ct.exi.core.EXIBodyDecoder;
import com.siemens.ct.exi.core.EXIBodyEncoder;
import com.siemens.ct.exi.core.EXIFactory;
import com.siemens.ct.exi.core.EXIStreamDecoder;
import com.siemens.ct.exi.core.EXIStreamEncoder;
import com.siemens.ct.exi.core.EncodingOptions;
import com.siemens.ct.exi.core.FidelityOptions;
import com.siemens.ct.exi.core.SchemaIdResolver;
import com.siemens.ct.exi.core.SelfContainedHandler;
import com.siemens.ct.exi.core.coder.EXIBodyDecoderInOrder;
import com.siemens.ct.exi.core.coder.EXIBodyDecoderInOrderSC;
import com.siemens.ct.exi.core.coder.EXIBodyDecoderReordered;
import com.siemens.ct.exi.core.coder.EXIBodyEncoderInOrder;
import com.siemens.ct.exi.core.coder.EXIBodyEncoderInOrderSC;
import com.siemens.ct.exi.core.coder.EXIBodyEncoderReordered;
import com.siemens.ct.exi.core.coder.EXIStreamDecoderImpl;
import com.siemens.ct.exi.core.coder.EXIStreamEncoderImpl;
import com.siemens.ct.exi.core.datatype.Datatype;
import com.siemens.ct.exi.core.datatype.strings.BoundedStringDecoderImpl;
import com.siemens.ct.exi.core.datatype.strings.BoundedStringEncoderImpl;
import com.siemens.ct.exi.core.datatype.strings.StringDecoder;
import com.siemens.ct.exi.core.datatype.strings.StringDecoderImpl;
import com.siemens.ct.exi.core.datatype.strings.StringEncoder;
import com.siemens.ct.exi.core.datatype.strings.StringEncoderImpl;
import com.siemens.ct.exi.core.exceptions.EXIException;
import com.siemens.ct.exi.core.exceptions.UnsupportedOption;
import com.siemens.ct.exi.core.grammars.Grammars;
import com.siemens.ct.exi.core.grammars.SchemaInformedGrammars;
import com.siemens.ct.exi.core.grammars.SchemaLessGrammars;
import com.siemens.ct.exi.core.types.LexicalTypeDecoder;
import com.siemens.ct.exi.core.types.LexicalTypeEncoder;
import com.siemens.ct.exi.core.types.StringTypeDecoder;
import com.siemens.ct.exi.core.types.StringTypeEncoder;
import com.siemens.ct.exi.core.types.TypeDecoder;
import com.siemens.ct.exi.core.types.TypeEncoder;
import com.siemens.ct.exi.core.types.TypedTypeDecoder;
import com.siemens.ct.exi.core.types.TypedTypeEncoder;
import com.siemens.ct.exi.core.util.sort.QNameSort;

/**
 * 
 * This is the default implementation of an <code>EXIFactory</code> class.
 * 
 * @see EXIFactory
 * 
 * @author Daniel.Peintner.EXT@siemens.com
 * @author Richard.Kuntschke@siemens.com
 * 
 */

public class DefaultEXIFactory implements EXIFactory {

	protected Grammars grammar;
	protected boolean isFragment;
	protected CodingMode codingMode;

	protected FidelityOptions fidelityOptions;
	protected EncodingOptions encodingOptions;
	protected DecodingOptions decodingOptions;

	protected SchemaIdResolver schemaIdResolver;

	protected QName[] dtrMapTypes;
	protected QName[] dtrMapRepresentations;
	protected Map<QName, Datatype> dtrMapRepresentationsDatatype;

	protected QName[] scElements;
	protected SelfContainedHandler scHandler;

	/* default: 1,000,000 */
	protected int blockSize = Constants.DEFAULT_BLOCK_SIZE;

	/* default: -1 == unbounded */
	protected int valueMaxLength = Constants.DEFAULT_VALUE_MAX_LENGTH;

	/* default: -1 == unbounded */
	protected int valuePartitionCapacity = Constants.DEFAULT_VALUE_PARTITON_CAPACITY;

	/* default: true */
	protected boolean localValuePartitions = true;

	/* default: unbounded (-1) */
	protected int maximumNumberOfBuiltInElementGrammars = -1;
	protected int maximumNumberOfBuiltInProductions = -1;
	/* default: false */
	protected boolean grammarLearningDisabled = false;

	/* shared strings */
	protected List<String> sharedStrings;

	/* non evolving grammars */
	protected boolean isUsingNonEvolvingGrammrs;

	protected static final QNameSort qnameSort = new QNameSort();

	protected DefaultEXIFactory() {
	}

	protected static void setDefaultValues(EXIFactory factory) {
		factory.setFidelityOptions(FidelityOptions.createDefault());
		factory.setEncodingOptions(EncodingOptions.createDefault());
		factory.setDecodingOptions(DecodingOptions.createDefault());
		factory.setCodingMode(CodingMode.BIT_PACKED);
		factory.setFragment(false);
		factory.setGrammars(new SchemaLessGrammars());

		// factory.setSchemaIdResolver(new DefaultSchemaIdResolver());
	}

	public static EXIFactory newInstance() {
		EXIFactory factory = new DefaultEXIFactory();

		// set default values
		setDefaultValues(factory);

		return factory;
	}

	public void setFidelityOptions(FidelityOptions fidelityOptions) {
		this.fidelityOptions = fidelityOptions;
	}

	public FidelityOptions getFidelityOptions() {
		return fidelityOptions;
	}

	// public void setProfile(String profileName) throws UnsupportedOption {
	// if (profileName == null) {
	// // un-set profile
	// this.profile = profileName;
	// // TODO profile(s)
	// } else if (UCD_PROFILE.equals(profileName)) {
	// this.profile = profileName;
	// // what does the profile define
	// // 1. valuePartitionCapacity == 0
	// this.setValuePartitionCapacity(0);
	// // 2. no built-in grammars --> no learning
	// // 3. no EXI Options in header
	// } else {
	// throw new UnsupportedOption("Profile '" + profileName
	// + "' unknown.");
	// }
	// }
	//
	// public boolean usesProfile(String profileName) {
	// return (profileName.equals(this.profile));
	// }

	public void setEncodingOptions(EncodingOptions encodingOptions) {
		this.encodingOptions = encodingOptions;
	}

	public EncodingOptions getEncodingOptions() {
		return encodingOptions;
	}

	public void setDecodingOptions(DecodingOptions decodingOptions) {
		this.decodingOptions = decodingOptions;
	}

	public DecodingOptions getDecodingOptions() {
		return decodingOptions;
	}

	public void setSchemaIdResolver(SchemaIdResolver schemaIdResolver) {
		this.schemaIdResolver = schemaIdResolver;
	}

	public SchemaIdResolver getSchemaIdResolver() {
		return this.schemaIdResolver;
	}

	public void setDatatypeRepresentationMap(QName[] dtrMapTypes,
			QName[] dtrMapRepresentations) {
		if (dtrMapTypes == null || dtrMapRepresentations == null
				|| dtrMapTypes.length != dtrMapRepresentations.length
				|| dtrMapTypes.length == 0) {
			// un-set dtrMap
			this.dtrMapTypes = null;
			this.dtrMapRepresentations = null;
		} else {
			this.dtrMapTypes = dtrMapTypes;
			this.dtrMapRepresentations = dtrMapRepresentations;
		}
	}

	public Datatype registerDatatypeRepresentationMapDatatype(
			QName dtrMapRepresentation, Datatype datatype) {
		if (this.dtrMapRepresentationsDatatype == null) {
			this.dtrMapRepresentationsDatatype = new HashMap<QName, Datatype>();
		}
		return this.dtrMapRepresentationsDatatype.put(dtrMapRepresentation,
				datatype);
	}

	public QName[] getDatatypeRepresentationMapTypes() {
		return dtrMapTypes;
	}

	public QName[] getDatatypeRepresentationMapRepresentations() {
		return dtrMapRepresentations;
	}

	public void setSelfContainedElements(QName[] scElements) {
		setSelfContainedElements(scElements, null);
	}

	public void setSelfContainedElements(QName[] scElements,
			SelfContainedHandler scHandler) {
		this.scElements = scElements;
		this.scHandler = scHandler;
	}

	public boolean isSelfContainedElement(QName element) {
		assert (element != null);
		String elementNS = element.getNamespaceURI();
		String elementLP = element.getLocalPart();
		if (scElements != null && scElements.length > 0) {
			for (int i = 0; i < scElements.length; i++) {
				QName qname = scElements[i];
				assert (qname != null);
				if (elementNS.matches(qname.getNamespaceURI())
						&& elementLP.matches(qname.getLocalPart())) {
					return true;
				}
				// if (qname.equals(element)) {
				// return true;
				// }
			}
		}
		return false;
	}

	public SelfContainedHandler getSelfContainedHandler() {
		return this.scHandler;
	}

	public void setGrammars(Grammars grammar) {
		assert (grammar != null);

		this.grammar = grammar;
	}

	public Grammars getGrammars() {
		return this.grammar;
	}

	protected boolean isSchemaInformed() {
		return grammar.isSchemaInformed();
	}

	public void setFragment(boolean isFragment) {
		this.isFragment = isFragment;
	}

	public boolean isFragment() {
		return isFragment;
	}

	public void setCodingMode(CodingMode codingMode) {
		this.codingMode = codingMode;
	}

	public CodingMode getCodingMode() {
		return this.codingMode;
	}

	public void setBlockSize(int blockSize) {
		if (blockSize < 0) {
			throw new RuntimeException(
					"EXI's blockSize has the be a positive number!");
		}
		this.blockSize = blockSize;
	}

	public int getBlockSize() {
		return blockSize;
	}

	public void setValueMaxLength(int valueMaxLength) {
		this.valueMaxLength = valueMaxLength;
	}

	public int getValueMaxLength() {
		return valueMaxLength;
	}

	public void setValuePartitionCapacity(int valuePartitionCapacity) {
		this.valuePartitionCapacity = valuePartitionCapacity;
	}

	public int getValuePartitionCapacity() {
		return valuePartitionCapacity;
	}

	public void setLocalValuePartitions(boolean useLocalValuePartitions) {
		this.localValuePartitions = useLocalValuePartitions;
	}

	public boolean isLocalValuePartitions() {
		return localValuePartitions;
	}

	public void setMaximumNumberOfBuiltInElementGrammars(
			int maximumNumberOfBuiltInElementGrammars) {
		if (maximumNumberOfBuiltInElementGrammars >= 0) {
			this.maximumNumberOfBuiltInElementGrammars = maximumNumberOfBuiltInElementGrammars;
		} else {
			this.maximumNumberOfBuiltInElementGrammars = -1;
		}
		checkGrammarLearningDisabled();
	}

	public int getMaximumNumberOfBuiltInElementGrammars() {
		return this.maximumNumberOfBuiltInElementGrammars;
	}

	public void setMaximumNumberOfBuiltInProductions(
			int maximumNumberOfBuiltInProductions) {
		if (maximumNumberOfBuiltInProductions >= 0) {
			this.maximumNumberOfBuiltInProductions = maximumNumberOfBuiltInProductions;
		} else {
			this.maximumNumberOfBuiltInProductions = -1;
		}
		checkGrammarLearningDisabled();
	}

	public int getMaximumNumberOfBuiltInProductions() {
		return this.maximumNumberOfBuiltInProductions;
	}

	private void checkGrammarLearningDisabled() {
		if (maximumNumberOfBuiltInElementGrammars >= 0
				|| maximumNumberOfBuiltInProductions >= 0) {
			grammarLearningDisabled = true;
		} else {
			grammarLearningDisabled = false;
		}
	}

	public boolean isGrammarLearningDisabled() {
		return this.grammarLearningDisabled;
	}

	public void setSharedStrings(List<String> sharedStrings) {
		this.sharedStrings = sharedStrings;
	}

	public List<String> getSharedStrings() {
		return this.sharedStrings;
	}

	// @Override
	public void setUsingNonEvolvingGrammars(boolean isNonEvolving) {
		this.isUsingNonEvolvingGrammrs = isNonEvolving;
	}

	// @Override
	public boolean isUsingNonEvolvingGrammars() {
		return this.isUsingNonEvolvingGrammrs;
	}

	// some consistency and sanity checks
	protected void doSanityCheck() throws EXIException {

		// Self-contained elements do not work with re-ordered
		if (fidelityOptions.isFidelityEnabled(FidelityOptions.FEATURE_SC)
				&& (codingMode == CodingMode.COMPRESSION || codingMode == CodingMode.PRE_COMPRESSION)) {
			throw new EXIException(
					"(Pre-)Compression and selfContained elements cannot work together");
		}

		if (!this.grammar.isSchemaInformed()) {
			this.maximumNumberOfBuiltInElementGrammars = -1;
			this.maximumNumberOfBuiltInProductions = -1;
			this.grammarLearningDisabled = false;
			// TODO warn user?
		}

		// blockSize in NON compression mode? Just ignore it!

		// canonical EXI (http://www.w3.org/TR/exi-c14n/)
		if (this.getEncodingOptions().isOptionEnabled(
				EncodingOptions.CANONICAL_EXI)) {
			updateFactoryAccordingCanonicalEXI();
		}
	}

	// public void setEXIBodyEncoder(String className) throws EXIException {
	// try {
	// ClassLoader classLoader = DefaultEXIFactory.class.getClassLoader();
	// Class<?> aClass = classLoader.loadClass(className);
	// Object aObject = aClass.newInstance();
	// if (!EXIBodyEncoder.class.isInstance(aObject)) {
	// throw new EXIException("Class does not implemement "
	// + EXIBodyEncoder.class);
	// }
	//
	// setEXIBodyEncoder((EXIBodyEncoder) aObject);
	//
	// } catch (ClassNotFoundException e) {
	// throw new EXIException(e);
	// } catch (InstantiationException e) {
	// throw new EXIException(e);
	// } catch (IllegalAccessException e) {
	// throw new EXIException(e);
	// }
	// }
	//
	// public void setEXIBodyEncoder(EXIBodyEncoder bodyEncoder)
	// throws EXIException {
	// this.bodyEncoder = bodyEncoder;
	// }
	//
	// public void setEXIBodyDecoder(String className) throws EXIException {
	// try {
	// ClassLoader classLoader = DefaultEXIFactory.class.getClassLoader();
	// Class<?> aClass = classLoader.loadClass(className);
	// Object aObject = aClass.newInstance();
	// if (!EXIBodyDecoder.class.isInstance(aObject)) {
	// throw new EXIException("Class does not implemement "
	// + EXIBodyDecoder.class);
	// }
	//
	// setEXIBodyDecoder((EXIBodyDecoder) aObject);
	//
	// } catch (ClassNotFoundException e) {
	// throw new EXIException(e);
	// } catch (InstantiationException e) {
	// throw new EXIException(e);
	// } catch (IllegalAccessException e) {
	// throw new EXIException(e);
	// }
	// }
	//
	// public void setEXIBodyDecoder(EXIBodyDecoder bodyDecoder)
	// throws EXIException {
	// this.bodyDecoder = bodyDecoder;
	// }

	public EXIBodyEncoder createEXIBodyEncoder() throws EXIException {
		// if (bodyEncoder != null) {
		// return bodyEncoder;
		// }

		doSanityCheck();

		if (codingMode == CodingMode.COMPRESSION
				|| codingMode == CodingMode.PRE_COMPRESSION) {
			return new EXIBodyEncoderReordered(this);
		} else {
			if (fidelityOptions.isFidelityEnabled(FidelityOptions.FEATURE_SC)) {
				return new EXIBodyEncoderInOrderSC(this);
			} else {
				return new EXIBodyEncoderInOrder(this);
			}
		}
	}

	public EXIStreamEncoder createEXIStreamEncoder() throws EXIException {
		doSanityCheck();

		return new EXIStreamEncoderImpl(this);
	}

	protected void updateFactoryAccordingCanonicalEXI()
			throws UnsupportedOption {
		// update canonical options according to canonical EXI rules

		// * A Canonical EXI Header MUST NOT begin with the optional EXI Cookie
		this.getEncodingOptions().unsetOption(EncodingOptions.INCLUDE_COOKIE);
		// * When the alignment option compression is set, pre-compress MUST be
		// used instead of compression.
		if (this.getCodingMode() == CodingMode.COMPRESSION) {
			this.setCodingMode(CodingMode.PRE_COMPRESSION);
		}
		// * datatypeRepresentationMap: the tuples are to be sorted
		// lexicographically according to the schema datatype first by {name}
		// then by {namespace}
		if (this.dtrMapTypes != null && this.dtrMapTypes.length > 0) {
			bubbleSort(this.dtrMapTypes, this.dtrMapRepresentations);
		}
	}

	protected void bubbleSort(QName[] dtrMapTypes, QName[] dtrMapRepresentations) {
		boolean swapped = true;
		int j = 0;
		QName tmpType;
		QName tmpRep;
		while (swapped) {
			swapped = false;
			j++;
			for (int i = 0; i < dtrMapTypes.length - j; i++) {
				// if (array[i] > array[i + 1]) {
				if (qnameSort.compare(dtrMapTypes[i], dtrMapTypes[i + 1]) > 0) {
					tmpType = dtrMapTypes[i];
					dtrMapTypes[i] = dtrMapTypes[i + 1];
					dtrMapTypes[i + 1] = tmpType;
					tmpRep = dtrMapRepresentations[i];
					dtrMapRepresentations[i] = dtrMapRepresentations[i + 1];
					dtrMapRepresentations[i + 1] = tmpRep;
					swapped = true;
				}
			}
		}
	}

	public EXIBodyDecoder createEXIBodyDecoder() throws EXIException {
		// if (bodyDecoder != null) {
		// return bodyDecoder;
		// }

		doSanityCheck();

		if (codingMode == CodingMode.COMPRESSION
				|| codingMode == CodingMode.PRE_COMPRESSION) {
			return new EXIBodyDecoderReordered(this);
		} else {
			if (fidelityOptions.isFidelityEnabled(FidelityOptions.FEATURE_SC)) {
				return new EXIBodyDecoderInOrderSC(this);
			} else {
				return new EXIBodyDecoderInOrder(this);
			}
		}
	}

	public EXIStreamDecoder createEXIStreamDecoder() throws EXIException {
		doSanityCheck();

		return new EXIStreamDecoderImpl(this);
	}

	public StringEncoder createStringEncoder() {
		// string encoder
		StringEncoder stringEncoder;
		if (getValueMaxLength() != Constants.DEFAULT_VALUE_MAX_LENGTH
				|| getValuePartitionCapacity() != Constants.DEFAULT_VALUE_PARTITON_CAPACITY) {
			stringEncoder = new BoundedStringEncoderImpl(
					isLocalValuePartitions(), getValueMaxLength(),
					getValuePartitionCapacity());
		} else {
			stringEncoder = new StringEncoderImpl(isLocalValuePartitions());
		}

		return stringEncoder;
	}

	public StringDecoder createStringDecoder() {
		// string Decoder
		StringDecoder stringDecoder;
		if (getValueMaxLength() != Constants.DEFAULT_VALUE_MAX_LENGTH
				|| getValuePartitionCapacity() != Constants.DEFAULT_VALUE_PARTITON_CAPACITY) {
			stringDecoder = new BoundedStringDecoderImpl(
					isLocalValuePartitions(), getValueMaxLength(),
					getValuePartitionCapacity());
		} else {
			stringDecoder = new StringDecoderImpl(isLocalValuePartitions());
		}

		return stringDecoder;
	}

	public TypeEncoder createTypeEncoder() throws EXIException {
		TypeEncoder typeEncoder;

		// create new type encoder
		if (isSchemaInformed()) {
			// type encoders
			checkDtrMap();

			if (fidelityOptions
					.isFidelityEnabled(FidelityOptions.FEATURE_LEXICAL_VALUE)) {
				typeEncoder = new LexicalTypeEncoder(dtrMapTypes,
						dtrMapRepresentations, dtrMapRepresentationsDatatype);
			} else {
				boolean doNormalize = this.getEncodingOptions()
						.isOptionEnabled(EncodingOptions.UTC_TIME);
				boolean canonical = this.getEncodingOptions()
						.isOptionEnabled(EncodingOptions.CANONICAL_EXI);
				typeEncoder = new TypedTypeEncoder(dtrMapTypes,
						dtrMapRepresentations, dtrMapRepresentationsDatatype,
						doNormalize, canonical);
			}

		} else {
			// use strings only
			typeEncoder = new StringTypeEncoder();
		}

		return typeEncoder;
	}

	private void checkDtrMap() throws EXIException {
		if (dtrMapTypes == null) {
			dtrMapRepresentations = null;
		} else {
			if (dtrMapRepresentations == null
					|| dtrMapTypes.length != dtrMapRepresentations.length) {
				throw new EXIException(
						"Number of arguments for DTR map must match.");
			}
		}
	}

	public TypeDecoder createTypeDecoder() throws EXIException {
		TypeDecoder typeDecoder;

		// create new type-decoder
		if (isSchemaInformed()) {
			// type decoders
			checkDtrMap();

			if (fidelityOptions
					.isFidelityEnabled(FidelityOptions.FEATURE_LEXICAL_VALUE)) {
				typeDecoder = new LexicalTypeDecoder(dtrMapTypes,
						dtrMapRepresentations, dtrMapRepresentationsDatatype);
			} else {
				typeDecoder = new TypedTypeDecoder(dtrMapTypes,
						dtrMapRepresentations, dtrMapRepresentationsDatatype);
			}
		} else {
			// strings only
			typeDecoder = new StringTypeDecoder();
		}

		return typeDecoder;
	}

	@Override
	public EXIFactory clone() {
		try {
			// shallow copy
			EXIFactory copy = (EXIFactory) super.clone();
			// return...
			return copy;

		} catch (CloneNotSupportedException e) {
			throw new IllegalStateException(e);
		}
	}

	@Override
	public boolean equals(Object o) {
		if (o instanceof EXIFactory) {
			EXIFactory other = (EXIFactory) o;
			// fidelity options
			if (!fidelityOptions.equals(other.getFidelityOptions())) {
				return false;
			}
			// fragment
			if (isFragment != other.isFragment()) {
				return false;
			}
			// datatype representation map
			if (!(Arrays.equals(this.dtrMapTypes,
					other.getDatatypeRepresentationMapTypes()) && Arrays
					.equals(this.dtrMapRepresentations,
							other.getDatatypeRepresentationMapRepresentations()))) {
				return false;
			}
			// coding mode
			if (getCodingMode() != other.getCodingMode()) {
				return false;
			}
			// block size
			if (getBlockSize() != other.getBlockSize()) {
				return false;
			}
			// value max length
			if (getValueMaxLength() != other.getValueMaxLength()) {
				return false;
			}
			// value partition capacity
			if (getValuePartitionCapacity() != other
					.getValuePartitionCapacity()) {
				return false;
			}

			// everything fine so far
			return true;
		}
		return false;
	}

	@Override
	public int hashCode() {
		return fidelityOptions.hashCode() ^ (isFragment ? 1 : 0)
				^ codingMode.hashCode() ^ blockSize ^ valueMaxLength
				^ valuePartitionCapacity;
	}

	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder();
		// grammar
		if (grammar.isSchemaInformed()) {
			SchemaInformedGrammars sig = (SchemaInformedGrammars) grammar;
			sb.append("[Schema-Informed=" + sig.getSchemaId() + "]");
		} else {
			sb.append("[Schema-Less]");
		}
		// coding-mode
		sb.append("[" + codingMode + "]");
		// fidelity options
		sb.append(fidelityOptions.toString());
		// fragment
		if (isFragment()) {
			sb.append("[Fragment]");
		}
		// dtr
		if (this.dtrMapTypes != null && this.dtrMapTypes.length > 0) {
			sb.append("[DTR Types=");
			for (int i = 0; i < dtrMapTypes.length; i++) {
				QName dtrMapType = dtrMapTypes[i];
				sb.append(dtrMapType + " ");
			}
			sb.append(", Representation=");
			for (int i = 0; i < dtrMapRepresentations.length; i++) {
				QName dtrMapRepresentation = dtrMapRepresentations[i];
				sb.append(dtrMapRepresentation + " ");
			}
			sb.append("]");
		}
		// sc elements
		if (this.scElements != null && this.scElements.length > 0) {
			sb.append("[SCElements=");
			for (int i = 0; i < scElements.length; i++) {
				QName scElement = scElements[i];
				sb.append(scElement + " ");
			}
			sb.append("]");
		}
		// blockSize, valueMaxLength, valuePartitionCapacity
		if (this.blockSize != Constants.DEFAULT_BLOCK_SIZE) {
			sb.append("[blockSize=" + blockSize + "]");
		}
		if (this.valueMaxLength != Constants.DEFAULT_VALUE_MAX_LENGTH) {
			sb.append("[valueMaxLength=" + valueMaxLength + "]");
		}
		if (this.valuePartitionCapacity != Constants.DEFAULT_VALUE_PARTITON_CAPACITY) {
			sb.append("[valuePartitionCapacity=" + valuePartitionCapacity + "]");
		}
		// localValuePartitions
		if (!isLocalValuePartitions()) {
			sb.append("[localValuePartitions=" + isLocalValuePartitions() + "]");
		}
		// maximumNumberOfBuiltInProductions
		if (this.getMaximumNumberOfBuiltInProductions() >= 0) {
			sb.append("[maximumNumberOfBuiltInProductions="
					+ getMaximumNumberOfBuiltInProductions() + "]");
		}
		// maximumNumberOfEvolvingBuiltInElementGrammars
		if (this.getMaximumNumberOfBuiltInElementGrammars() >= 0) {
			sb.append("[maximumNumberOfEvolvingBuiltInElementGrammars="
					+ this.getMaximumNumberOfBuiltInElementGrammars() + "]");
		}

		return sb.toString();
	}
}
