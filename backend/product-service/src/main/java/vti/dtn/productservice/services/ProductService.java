package vti.dtn.productservice.services;

import vti.dtn.productservice.dtos.requests.ProductRequest;
import vti.dtn.productservice.dtos.responses.ProductResponse;

import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ quản lý danh mục sản phẩm.
 */
public interface ProductService {

    /**
     * Lấy toàn bộ danh sách sản phẩm.
     *
     * @return danh sách sản phẩm
     */
    List<ProductResponse> findAll();

    /**
     * Tìm một sản phẩm theo ID.
     *
     * @param id ID sản phẩm
     * @return thông tin sản phẩm
     */
    ProductResponse find(UUID id);

    /**
     * Trả về các sản phẩm có ID nằm trong danh sách; ID không tồn tại bị bỏ qua.
     *
     * @param ids danh sách ID sản phẩm
     * @return danh sách sản phẩm tìm thấy
     */
    List<ProductResponse> findByIds(List<UUID> ids);

    /**
     * Tạo mới một sản phẩm.
     *
     * @param request thông tin sản phẩm cần tạo
     * @return sản phẩm vừa được lưu
     */
    ProductResponse create(ProductRequest request);

    /**
     * Cập nhật toàn bộ thông tin của một sản phẩm đã có.
     *
     * @param id      ID sản phẩm cần cập nhật
     * @param request thông tin mới của sản phẩm
     * @return sản phẩm sau khi cập nhật
     */
    ProductResponse update(UUID id, ProductRequest request);

    /**
     * Xoá một sản phẩm theo ID.
     *
     * @param id ID sản phẩm cần xoá
     */
    void delete(UUID id);
}
