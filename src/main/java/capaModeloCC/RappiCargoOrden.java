package capaModeloCC;

import java.util.ArrayList;

public class RappiCargoOrden {

    private String orderId;
    private String inStoreReferenceId;

    private int totalValue;
    private int userTip;

    private String vehicleType;
    private String paymentMethod;

    // Picking Point
    private String externalPickingPointId;
    private String instructions;

    // Cliente
    private String email;
    private String phone;
    private String phoneCountryCode;
    private String firstName;
    private String lastName;
    private String address;
    private double lat;
    private double lng;
    private String complement;
    private String city;
    private String comments;
    private int idcliente;
    
    
	/** Propina que paga Pizza Americana (partner_tip). 0 = sin propina. */
	private int partnerTip;
	public int getPartnerTip() {
		return partnerTip;
	}
	public void setPartnerTip(int partnerTip) {
		this.partnerTip = partnerTip;
	}
	public int getIdcliente() {
		return idcliente;
	}
	public void setIdcliente(int idcliente) {
		this.idcliente = idcliente;
	}
	public String getOrderId() {
		return orderId;
	}
	public void setOrderId(String orderId) {
		this.orderId = orderId;
	}
	public String getInStoreReferenceId() {
		return inStoreReferenceId;
	}
	public void setInStoreReferenceId(String inStoreReferenceId) {
		this.inStoreReferenceId = inStoreReferenceId;
	}
	public int getTotalValue() {
		return totalValue;
	}
	public void setTotalValue(int totalValue) {
		this.totalValue = totalValue;
	}
	public int getUserTip() {
		return userTip;
	}
	public void setUserTip(int userTip) {
		this.userTip = userTip;
	}
	public String getVehicleType() {
		return vehicleType;
	}
	public void setVehicleType(String vehicleType) {
		this.vehicleType = vehicleType;
	}
	public String getPaymentMethod() {
		return paymentMethod;
	}
	public void setPaymentMethod(String paymentMethod) {
		this.paymentMethod = paymentMethod;
	}
	public String getExternalPickingPointId() {
		return externalPickingPointId;
	}
	public void setExternalPickingPointId(String externalPickingPointId) {
		this.externalPickingPointId = externalPickingPointId;
	}
	public String getInstructions() {
		return instructions;
	}
	public void setInstructions(String instructions) {
		this.instructions = instructions;
	}
	private ArrayList<RappiCargoProducto> products = new ArrayList<>();

	public ArrayList<RappiCargoProducto> getProducts() {
	    return products;
	}

	public void setProducts(ArrayList<RappiCargoProducto> products) {
	    this.products = products;
	}
	public String getEmail() {
		return email;
	}
	public void setEmail(String email) {
		this.email = email;
	}
	public String getPhone() {
		return phone;
	}
	public void setPhone(String phone) {
		this.phone = phone;
	}
	public String getPhoneCountryCode() {
		return phoneCountryCode;
	}
	public void setPhoneCountryCode(String phoneCountryCode) {
		this.phoneCountryCode = phoneCountryCode;
	}
	public String getFirstName() {
		return firstName;
	}
	public void setFirstName(String firstName) {
		this.firstName = firstName;
	}
	public String getLastName() {
		return lastName;
	}
	public void setLastName(String lastName) {
		this.lastName = lastName;
	}
	public String getAddress() {
		return address;
	}
	public void setAddress(String address) {
		this.address = address;
	}
	public double getLat() {
		return lat;
	}
	public void setLat(double lat) {
		this.lat = lat;
	}
	public double getLng() {
		return lng;
	}
	public void setLng(double lng) {
		this.lng = lng;
	}
	public String getComplement() {
		return complement;
	}
	public void setComplement(String complement) {
		this.complement = complement;
	}
	public String getCity() {
		return city;
	}
	public void setCity(String city) {
		this.city = city;
	}
	public String getComments() {
		return comments;
	}
	public void setComments(String comments) {
		this.comments = comments;
	}
	

	public static class RappiCargoProducto  {

	    private String productId;
	    private String productName;
	    private String productDescription;
	    private int units;
	    private int unitPrice;
	    
	    public String getProductId() {
	        return productId;
	    }

	    public void setProductId(String productId) {
	        this.productId = productId;
	    }

	    public String getProductName() {
	        return productName;
	    }

	    public void setProductName(String productName) {
	        this.productName = productName;
	    }

	    public String getProductDescription() {
	        return productDescription;
	    }

	    public void setProductDescription(String productDescription) {
	        this.productDescription = productDescription;
	    }

	    public int getUnits() {
	        return units;
	    }

	    public void setUnits(int units) {
	        this.units = units;
	    }

	    public int getUnitPrice() {
	        return unitPrice;
	    }

	    public void setUnitPrice(int unitPrice) {
	        this.unitPrice = unitPrice;
	    }

	}
}
